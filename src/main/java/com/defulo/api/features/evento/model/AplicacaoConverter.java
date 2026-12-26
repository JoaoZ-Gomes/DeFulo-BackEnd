package com.defulo.api.features.evento.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

/** Guarda a aplicação como JSON em uma coluna do evento. */
@Converter
public class AplicacaoConverter implements AttributeConverter<Aplicacao, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(Aplicacao aplicacao) {
        return aplicacao == null ? null : JSON.writeValueAsString(aplicacao);
    }

    @Override
    public Aplicacao convertToEntityAttribute(String json) {
        return json == null ? null : JSON.readValue(json, Aplicacao.class);
    }
}
