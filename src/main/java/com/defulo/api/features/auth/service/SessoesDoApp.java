package com.defulo.api.features.auth.service;

import com.defulo.api.features.auth.model.Sessao;
import com.defulo.api.features.auth.repository.SessaoRepository;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.infrastructure.exception.InvalidTokenException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sessões de 30 dias, contados do último uso.
 *
 * <p>O código não troca a cada renovação: com o sinal fraco do campo, a resposta com o
 * código novo poderia se perder e desconectar a pessoa.
 */
@Component
@RequiredArgsConstructor
@Transactional
public class SessoesDoApp {

    private static final Duration VALIDADE = Duration.ofDays(30);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final SessaoRepository repository;

    /** Abre uma sessão e devolve o código de renovação. */
    public String abrir(Usuario usuario) {
        LocalDateTime agora = LocalDateTime.now();
        repository.deleteByUsuarioIdAndExpiraEmBefore(usuario.getId(), agora);

        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Sessao sessao = new Sessao();
        sessao.setUsuario(usuario);
        sessao.setTokenHash(hash(codigo));
        sessao.setCriadaEm(agora);
        sessao.setExpiraEm(agora.plus(VALIDADE));
        repository.save(sessao);
        return codigo;
    }

    /** Confere o código, estende a sessão e devolve quem é o dono. */
    public Usuario usar(String codigo) {
        LocalDateTime agora = LocalDateTime.now();
        Sessao sessao = repository.findByTokenHash(hash(codigo))
                .filter(s -> s.getExpiraEm().isAfter(agora) && s.getUsuario().isEnabled())
                .orElseThrow(() -> new InvalidTokenException("Sua sessão expirou. Entre novamente."));
        sessao.setExpiraEm(agora.plus(VALIDADE));
        return sessao.getUsuario();
    }

    public void encerrar(String codigo) {
        repository.deleteByTokenHash(hash(codigo));
    }

    /** Encerra as sessões da pessoa, menos a do código informado, se houver. */
    public void encerrarOutras(Long usuarioId, String codigoAtual) {
        repository.deleteByUsuarioIdAndTokenHashNot(usuarioId, codigoAtual == null ? "" : hash(codigoAtual));
    }

    private static String hash(String codigo) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
