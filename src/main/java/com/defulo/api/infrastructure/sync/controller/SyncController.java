package com.defulo.api.infrastructure.sync.controller;

import com.defulo.api.infrastructure.sync.dto.*;
import com.defulo.api.infrastructure.sync.service.SyncPullService;
import com.defulo.api.infrastructure.sync.service.SyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controller para endpoints de sincronização offline-first.
 *
 * Endpoints:
 *  GET  /api/health          — verificação de conectividade
 *  POST /api/sync/push       — envio de operações offline em lote
 *  GET  /api/sync/pull       — busca de dados modificados (incremental)
 *  GET  /api/sync/status/:id — estado do último sync de um dispositivo
 *  POST /api/auth/refresh    — renovação do token JWT
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Sincronização", description = "Endpoints para sincronização offline-first")
public class SyncController {

    private final SyncService syncService;
    private final SyncPullService syncPullService;

    // ─── HEALTH ────────────────────────────────────────────────────────────────

    @GetMapping("/health")
    @Operation(summary = "Health check do servidor", description = "Verifica se o servidor está disponível")
    public ResponseEntity<HealthCheckResponse> health() {
        return ResponseEntity.ok(new HealthCheckResponse(
            "ok",
            OffsetDateTime.now().toString(),
            "DeFulo Backend v1.0"
        ));
    }

    // ─── PUSH ──────────────────────────────────────────────────────────────────

    @PostMapping("/sync/push")
    @Operation(
        summary = "Sincronizar operações do cliente",
        description = "Recebe lote de operações (CREATE/UPDATE/DELETE) para processar no servidor de forma idempotente"
    )
    public ResponseEntity<SyncPushResponseDTO> pushSync(@RequestBody @Valid SyncPushRequestDTO request) {

        SyncPushResponseDTO response = syncService.processPushSync(request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    // ─── PULL ──────────────────────────────────────────────────────────────────

    @GetMapping("/sync/pull")
    @Operation(
        summary = "Buscar dados atualizados",
        description = "Retorna registros modificados no servidor desde o timestamp fornecido (ISO 8601)"
    )
    public ResponseEntity<SyncPullResponseDTO> pullSync(@RequestParam("since") String since) {

        SyncPullResponseDTO response = syncPullService.performPullSync(since);
        return ResponseEntity.ok(response);
    }

    // ─── STATUS ────────────────────────────────────────────────────────────────

    @GetMapping("/sync/status/{deviceId}")
    @Operation(
        summary = "Obter status de sincronização",
        description = "Retorna o estado do último sync para um dispositivo específico"
    )
    public ResponseEntity<SyncStatusDTO> getSyncStatus(@PathVariable String deviceId) {
        return ResponseEntity.ok(syncService.getSyncStatus(deviceId));
    }
}
