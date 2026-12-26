package com.defulo.api.features.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Troca da própria senha")
public record TrocaDeSenhaRequest(
        @NotBlank(message = "Informe a senha atual.")
        String senhaAtual,

        @NotBlank(message = "Informe a senha nova.")
        @Size(min = 6, max = 72, message = "A senha deve ter entre 6 e 72 caracteres.")
        String novaSenha,

        @Schema(description = "Código da sessão deste aparelho, para ele continuar conectado. Os outros sempre saem")
        String refreshToken
) {}
