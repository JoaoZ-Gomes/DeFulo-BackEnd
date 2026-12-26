package com.defulo.api.infrastructure.sync.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Requisição de push enviada pelo cliente com lote de operações
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SyncPushRequestDTO {

    @NotBlank(message = "deviceId é obrigatório")
    @JsonProperty("deviceId")
    private String deviceId;  // UUID do dispositivo

    @NotNull(message = "items é obrigatório")
    @JsonProperty("items")
    private List<SyncItemDTO> items;  // Lote de operações
}
