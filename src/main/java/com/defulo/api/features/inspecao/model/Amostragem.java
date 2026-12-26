package com.defulo.api.features.inspecao.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Contagem de uma praga nos pontos avaliados do talhão. */
public record Amostragem(
        @NotBlank(message = "Informe a praga da amostragem.")
        @Size(max = 150, message = "A praga deve ter no máximo 150 caracteres.")
        String praga,

        /** O que foi contado (ex: "lagartas por metro"). */
        @NotBlank(message = "Informe o que foi contado na amostragem.")
        @Size(max = 60, message = "O que foi contado deve ter no máximo 60 caracteres.")
        String unidade,

        /** Valor de cada ponto, na ordem em que foi avaliado. */
        @NotEmpty(message = "Informe a contagem de ao menos um ponto.")
        @Size(max = 100, message = "A amostragem aceita até 100 pontos.")
        List<@NotNull(message = "Há um ponto sem contagem.")
             @DecimalMin(value = "0.0", message = "A contagem não pode ser negativa.") Double> contagens,

        /** Média a partir da qual o engenheiro indica o controle; ele define em cada laudo. */
        @NotNull(message = "Informe o nível de controle.")
        @DecimalMin(value = "0.0", inclusive = false, message = "O nível de controle deve ser maior que zero.")
        Double nivelDeControle
) {}
