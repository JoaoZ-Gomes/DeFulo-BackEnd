package com.defulo.api.features.evento.dto.request;

import com.defulo.api.features.evento.model.Aplicacao;
import com.defulo.api.features.evento.model.StatusEvento;
import com.defulo.api.features.evento.model.TipoEvento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record EventoUpdateRequestDTO(

        @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
        String nome,

        @Size(min = 3, max = 5000, message = "A descrição deve ter entre 3 e 5000 caracteres.")
        String descricao,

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

        /** Zero apaga o custo informado antes. */
        @DecimalMin(value = "0.0", message = "O custo não pode ser negativo.")
        @Digits(integer = 12, fraction = 2, message = "O custo deve ter no máximo 2 casas decimais.")
        BigDecimal custo,

        TipoEvento tipo

) {}
