package com.defulo.api.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class AdminInicialTests {

    private final UsuarioRepository repository = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Test
    void criaOPrimeiroAdministradorComSenhaCriptografada() {
        iniciar("dona@teste.local", "uma-senha-bem-longa");

        var salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).save(salvo.capture());
        assertThat(salvo.getValue().getPerfil()).isEqualTo(Perfil.ADM);
        assertThat(encoder.matches("uma-senha-bem-longa", salvo.getValue().getSenha())).isTrue();
    }

    @Test
    void naoCriaSemVariaveisNemSeJaHouverAdministrador() {
        iniciar("", "");
        when(repository.existsByPerfil(Perfil.ADM)).thenReturn(true);
        iniciar("dona@teste.local", "uma-senha-bem-longa");

        verify(repository, never()).save(any());
    }

    @Test
    void recusaSenhaCurta() {
        assertThatThrownBy(() -> iniciar("dona@teste.local", "curta")).isInstanceOf(IllegalStateException.class);
    }

    private void iniciar(String email, String senha) {
        var admin = new AdminInicial(repository, encoder);
        ReflectionTestUtils.setField(admin, "email", email);
        ReflectionTestUtils.setField(admin, "senha", senha);
        admin.run(null);
    }
}
