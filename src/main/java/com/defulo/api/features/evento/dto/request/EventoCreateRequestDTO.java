package com.defulo.api.features.evento.dto.request;

import com.defulo.api.features.evento.model.Aplicacao;
import com.defulo.api.features.evento.model.StatusEvento;
import com.defulo.api.features.evento.model.TipoEvento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * DTO de entrada para criação de um Evento de Manejo.
 * talhaoId é obrigatório para vincular o evento a um talhão existente.
 */
public record EventoCreateRequestDTO(

        @NotBlank(message = "O nome é obrigatório.")
        @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
        String nome,

        @NotBlank(message = "A descrição é obrigatória.")
        @Size(min = 3, max = 5000, message = "A descrição deve ter entre 3 e 5000 caracteres.")
        String descricao,

        @NotNull(message = "O tipo do evento é obrigatório.")
        TipoEvento tipo,

        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade deve ser maior que zero.")
        Double quantidadeValor,

        @Size(max = 20, message = "A unidade deve ter no máximo 20 caracteres.")
        String quantidadeUnidade,

        @Size(max = 100, message = "A quantidade informada deve ter no máximo 100 caracteres.")
        String quantidadeInformada,

        @Size(max = 100, message = "O responsável deve ter no máximo 100 caracteres.")
        String responsavel,

        StatusEvento status,

        @Valid
        Aplicacao aplicacao,

        @DecimalMin(value = "0.0", message = "O custo não pode ser negativo.")
        @Digits(integer = 12, fraction = 2, message = "O custo deve ter no máximo 2 casas decimais.")
        BigDecimal custo,

        /** Opcional: sem ela, o evento entra na safra aberta do talhão. */
        Long safraId,

        @NotNull(message = "O ID do talhão é obrigatório.")
        Long talhaoId

) {}
