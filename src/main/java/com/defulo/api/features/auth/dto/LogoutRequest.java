package com.defulo.api.features.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Sessão a encerrar")
public record LogoutRequest(
        @NotBlank(message = "O refreshToken é obrigatório.")
        String refreshToken
) {}
