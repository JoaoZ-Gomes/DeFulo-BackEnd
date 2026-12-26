package com.defulo.api.features.usuario.dto.response;

import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.StatusCadastro;
import java.time.LocalDateTime;

/**
 * DTO de resposta do usuário. Não expõe a senha por segurança.
 */
public record UsuarioResponseDTO(
        Long id,
        String nome,
        String email,
        String cpf,
        String telefone,
        String crea,
        Perfil perfil,
        StatusCadastro statusCadastro,
        Long talhaoId,
        LocalDateTime dataCriacao,
        LocalDateTime dataAtualizacao
) { }
