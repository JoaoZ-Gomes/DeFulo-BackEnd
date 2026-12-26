package com.defulo.api.features.evento.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** O que foi aplicado em uma pulverização. A mistura no tanque pode ter vários produtos. */
public record Aplicacao(
        @NotEmpty(message = "Informe ao menos um produto aplicado.")
        @Size(max = 10, message = "Uma aplicação aceita até 10 produtos.")
        List<@NotNull(message = "Produto inválido.") @Valid Produto> produtos,

        @Size(max = 200, message = "O alvo deve ter no máximo 200 caracteres.")
        String alvo,

        @DecimalMin(value = "0.0", inclusive = false, message = "A área aplicada deve ser maior que zero.")
        Double areaHa,

        /** Em litros por hectare. */
        @DecimalMin(value = "0.0", inclusive = false, message = "O volume de calda deve ser maior que zero.")
        Double volumeCalda
) {
    public record Produto(
            @NotBlank(message = "Informe o nome do produto.")
            @Size(max = 150, message = "O produto deve ter no máximo 150 caracteres.")
            String nome,

            @NotNull(message = "Informe a dose do produto.")
            @DecimalMin(value = "0.0", inclusive = false, message = "A dose deve ser maior que zero.")
            Double dose,

            @NotBlank(message = "Informe a unidade da dose.")
            @Size(max = 20, message = "A unidade da dose deve ter no máximo 20 caracteres.")
            String unidade,

            /** Dias entre a aplicação e a colheita. */
            @NotNull(message = "Informe a carência do produto.")
            @Min(value = 0, message = "A carência não pode ser negativa.")
            @Max(value = 365, message = "A carência deve ter no máximo 365 dias.")
            Integer carenciaDias
    ) {}
}
