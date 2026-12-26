package com.defulo.api.features.inspecao.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Guarda as amostragens como JSON em uma coluna do laudo. */
@Converter
public class AmostragensConverter implements AttributeConverter<List<Amostragem>, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<Amostragem> amostragens) {
        return amostragens == null || amostragens.isEmpty() ? null : JSON.writeValueAsString(amostragens);
    }

    @Override
    public List<Amostragem> convertToEntityAttribute(String json) {
        return json == null ? List.of() : JSON.readValue(json, new TypeReference<>() {});
    }
}
