package com.defulo.api.features.fazenda.dto.request;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO de atualização de Fazenda.
 * Todos os campos são opcionais — apenas os não-nulos serão aplicados.
 */
public record FazendaUpdateRequestDTO(

        @Size(min = 2, max = 100, message = "O nome deve ter entre 2 e 100 caracteres.")
        String nome,

        @Positive(message = "A área total deve ser um valor positivo.")
        BigDecimal areaTotal,

        @Size(max = 50, message = "A cultura deve ter no máximo 50 caracteres.")
        String cultura,

        @Size(max = 200, message = "A localização deve ter no máximo 200 caracteres.")
        String localizacao

) {}
