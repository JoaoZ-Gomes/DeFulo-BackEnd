package com.defulo.api.features.safra.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Safra completa, tanto para criar como para atualizar. Sem {@code encerradaEm}, ela está aberta. */
public record SafraRequestDTO(

        @NotNull(message = "O ID do talhão é obrigatório.")
        Long talhaoId,

        @NotBlank(message = "A cultura da safra é obrigatória.")
        @Size(max = 50, message = "A cultura deve ter no máximo 50 caracteres.")
        String cultura,

        @Size(max = 100, message = "A cultivar deve ter no máximo 100 caracteres.")
        String cultivar,

        @NotNull(message = "A data de plantio é obrigatória.")
        LocalDate dataPlantio,

        @NotNull(message = "A área plantada é obrigatória.")
        @DecimalMin(value = "0.0", inclusive = false, message = "A área plantada deve ser maior que zero.")
        Double areaHa,

        LocalDate encerradaEm,

        /** Zero é possível: a lavoura pode ter sido perdida. */
        @DecimalMin(value = "0.0", message = "O total colhido não pode ser negativo.")
        Double producaoKg
) {}
