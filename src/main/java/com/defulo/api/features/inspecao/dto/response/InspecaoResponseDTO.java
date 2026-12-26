package com.defulo.api.features.inspecao.dto.response;

import com.defulo.api.features.inspecao.model.Amostragem;
import com.defulo.api.features.inspecao.model.EstagioFenologico;
import com.defulo.api.features.inspecao.model.NivelInfestacao;
import java.time.LocalDateTime;
import java.util.List;

/** Laudo de inspeção. {@code pragas} é um array JSON em texto, como gravado pelo app. */
public record InspecaoResponseDTO(
        Long id,
        String localId,
        String deviceId,
        LocalDateTime dataInspecao,
        EstagioFenologico estagioFenologico,
        NivelInfestacao nivelInfestacao,
        String pragas,
        String observacoesTecnicas,
        String recomendacaoManejo,
        String latitude,
        String longitude,
        String fotoUrl,
        List<Amostragem> amostragens,
        Long safraId,
        Long talhaoId,
        Long fazendaId,
        Long engenheiroId,
        String engenheiroNome,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {}
