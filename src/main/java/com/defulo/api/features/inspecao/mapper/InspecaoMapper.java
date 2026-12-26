package com.defulo.api.features.inspecao.mapper;

import com.defulo.api.features.inspecao.dto.response.InspecaoResponseDTO;
import com.defulo.api.features.inspecao.model.InspecaoCampo;
import org.springframework.stereotype.Component;

@Component
public class InspecaoMapper {

    public InspecaoResponseDTO toResponseDTO(InspecaoCampo entity) {
        return new InspecaoResponseDTO(
                entity.getId(),
                entity.getLocalId(),
                entity.getDeviceId(),
                entity.getDataInspecao(),
                entity.getEstagioFenologico(),
                entity.getNivelInfestacao(),
                entity.getPragas(),
                entity.getObservacoesTecnicas(),
                entity.getRecomendacaoManejo(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getFotoUrl(),
                entity.getAmostragens(),
                entity.getSafra() != null ? entity.getSafra().getId() : null,
                entity.getTalhao().getId(),
                entity.getFazenda().getId(),
                entity.getEngenheiro().getId(),
                entity.getEngenheiro().getNome(),
                entity.getCriadoEm(),
                entity.getAtualizadoEm()
        );
    }
}
