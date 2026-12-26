package com.defulo.api.features.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Novo token JWT")
public record TokenRefreshResponse(String token) {}
