package com.defulo.api.features.usuario.service;

import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Regras comuns ao cadastro de qualquer tipo de usuário. */
@Component
@RequiredArgsConstructor
public class ValidadorCadastroUsuario {

    private final UsuarioRepository repository;

    public void exigirInedito(String email, String cpf) {
        if (repository.existsByEmail(email)) {
            throw new RegraDeNegocioException("Este email já está cadastrado no sistema.");
        }
        if (cpf != null && repository.existsByCpf(cpf)) {
            throw new RegraDeNegocioException("Este CPF já está cadastrado no sistema.");
        }
    }
}
