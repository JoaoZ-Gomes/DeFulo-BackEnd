package com.defulo.api.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileStorageServiceTests {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};

    @TempDir
    private Path pasta;
    private FileStorageService service;

    @BeforeEach
    void preparar() {
        service = new FileStorageService(pasta.resolve("storage").toString());
    }

    @Test
    void gravaELeAFoto() throws Exception {
        String url = service.salvarImagemBase64(
                "data:image/jpeg;base64," + base64(JPEG), "inspecoes", "abc");

        assertThat(url).isEqualTo("/api/files/inspecoes/abc.jpg");
        assertThat(service.carregar("inspecoes", "abc.jpg").getContentAsByteArray()).isEqualTo(JPEG);
    }

    @Test
    void naoGravaNemLeForaDaPasta() throws Exception {
        Files.writeString(pasta.resolve("segredo.txt"), "x");

        assertThatThrownBy(() -> service.salvarImagemBase64(base64(JPEG), "inspecoes", "../../fora"))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThat(pasta.resolve("fora.jpg")).doesNotExist();
        assertThatThrownBy(() -> service.carregar("..", "segredo.txt"))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void recusaOQueNaoEFoto() {
        assertThatThrownBy(() -> service.salvarImagemBase64(base64("<html>".getBytes()), "inspecoes", "a"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> service.salvarImagemBase64("não é base64", "inspecoes", "a"))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> service.salvarImagemBase64("A".repeat(15_000_000), "inspecoes", "a"))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("10 MB");
    }

    private static String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }
}
