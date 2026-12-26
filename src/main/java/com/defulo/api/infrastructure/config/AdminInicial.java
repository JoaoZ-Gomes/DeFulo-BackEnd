package com.defulo.api.infrastructure.config;

import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro administrador a partir de ADMIN_EMAIL e ADMIN_SENHA.
 * Não faz nada se as variáveis estiverem vazias ou se já houver um administrador.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInicial implements ApplicationRunner {

    private static final int TAMANHO_MINIMO_DA_SENHA = 12;

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String email;
    @Value("${app.admin.senha:}")
    private String senha;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || senha.isBlank() || repository.existsByPerfil(Perfil.ADM)) {
            return;
        }
        if (senha.length() < TAMANHO_MINIMO_DA_SENHA) {
            throw new IllegalStateException(
                    "ADMIN_SENHA precisa ter pelo menos " + TAMANHO_MINIMO_DA_SENHA + " caracteres.");
        }
        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(email);
        admin.setSenha(passwordEncoder.encode(senha));
        admin.setPerfil(Perfil.ADM);
        repository.save(admin);
        log.info("Primeiro administrador criado. ADMIN_EMAIL e ADMIN_SENHA já podem ser removidas.");
    }
}
