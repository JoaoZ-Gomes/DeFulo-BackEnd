package com.defulo.api.infrastructure.storage;

import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

/** Guarda em disco as fotos de evidência das inspeções. */
@Service
public class FileStorageService {

    private static final int TAMANHO_MAXIMO = 10 * 1024 * 1024;

    private final Path raiz;

    public FileStorageService(@Value("${app.storage.base-path:./storage}") String basePath) {
        this.raiz = Paths.get(basePath).toAbsolutePath().normalize();
    }

    /**
     * Grava uma foto JPEG ou PNG recebida em Base64 (com ou sem o prefixo "data:image/...;base64,").
     *
     * @return caminho para {@code GET /api/files/{subpasta}/{arquivo}}
     */
    public String salvarImagemBase64(String base64, String subpasta, String nomeArquivo) {
        byte[] imagem = decodificar(base64);
        String arquivo = nomeArquivo + ".jpg";
        Path destino = resolver(subpasta, arquivo);
        try {
            Files.createDirectories(destino.getParent());
            Files.write(destino, imagem);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar a foto", e);
        }
        return "/api/files/" + subpasta + "/" + arquivo;
    }

    public Resource carregar(String subpasta, String nomeArquivo) {
        try {
            Resource resource = new UrlResource(resolver(subpasta, nomeArquivo).toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
        } catch (MalformedURLException e) {
            // Nome que não forma um caminho válido: mesma resposta de arquivo inexistente.
        }
        throw naoEncontrado(nomeArquivo);
    }

    private static byte[] decodificar(String base64) {
        // Base64 ocupa 4/3 do tamanho original; a folga cobre o prefixo data:.
        if (base64.length() > TAMANHO_MAXIMO / 3 * 4 + 100) {
            throw new RegraDeNegocioException("A foto deve ter no máximo 10 MB.");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64.substring(base64.indexOf(',') + 1));
        } catch (IllegalArgumentException e) {
            throw new RegraDeNegocioException("A foto não está em Base64 válido.");
        }
        boolean jpeg = comecaCom(bytes, 0xFF, 0xD8, 0xFF);
        boolean png = comecaCom(bytes, 0x89, 'P', 'N', 'G');
        if (!jpeg && !png) {
            throw new RegraDeNegocioException("A foto deve ser JPEG ou PNG.");
        }
        return bytes;
    }

    private static boolean comecaCom(byte[] bytes, int... assinatura) {
        if (bytes.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((bytes[i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }

    /** Resolve o caminho e garante que ele fica dentro da subpasta de armazenamento. */
    private Path resolver(String subpasta, String nomeArquivo) {
        Path diretorio = raiz.resolve(subpasta).normalize();
        Path arquivo = diretorio.resolve(nomeArquivo).normalize();
        if (!diretorio.startsWith(raiz) || diretorio.equals(raiz) || !arquivo.startsWith(diretorio)) {
            throw naoEncontrado(nomeArquivo);
        }
        return arquivo;
    }

    private static RecursoNaoEncontradoException naoEncontrado(String nomeArquivo) {
        return new RecursoNaoEncontradoException("Arquivo não encontrado: " + nomeArquivo);
    }
}
