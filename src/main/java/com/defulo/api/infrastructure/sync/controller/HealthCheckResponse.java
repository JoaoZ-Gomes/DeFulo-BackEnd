package com.defulo.api.infrastructure.sync.controller;

/** Resposta usada pelo app para saber se o servidor está no ar. */
public record HealthCheckResponse(String status, String timestamp, String version) {}
