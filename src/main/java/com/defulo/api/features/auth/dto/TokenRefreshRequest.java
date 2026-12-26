package com.defulo.api.features.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Informe o refreshToken recebido no login ou, se preferir, o token de acesso ainda válido")
public record TokenRefreshRequest(String token, String refreshToken) {}
