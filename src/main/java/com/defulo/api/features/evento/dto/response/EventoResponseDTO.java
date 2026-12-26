package com.defulo.api.features.evento.dto.response;

import com.defulo.api.features.evento.model.Aplicacao;
import com.defulo.api.features.evento.model.StatusEvento;
import com.defulo.api.features.evento.model.TipoEvento;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de resposta para Evento de Manejo.
 * Nunca expõe entidades diretamente para evitar lazy-loading e loops de serialização.
 */
public record EventoResponseDTO(

        Long id,
        String nome,
        String descricao,
        LocalDateTime data,
        TipoEvento tipo,

        Double quantidadeValor,
        String quantidadeUnidade,
        String quantidadeInformada,

        String responsavel,
        StatusEvento status,
        Aplicacao aplicacao,
        BigDecimal custo,
        Long safraId,

        Long talhaoId,
        String talhaoNumero,

        Long rtvId,
        String rtvNome

) {}
