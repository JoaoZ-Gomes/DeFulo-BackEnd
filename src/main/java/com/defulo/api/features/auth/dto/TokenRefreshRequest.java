package com.defulo.api.features.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token atual, ainda válido, a ser renovado")
public record TokenRefreshRequest(String token) {}
