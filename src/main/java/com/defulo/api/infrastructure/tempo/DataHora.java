package com.defulo.api.infrastructure.tempo;

import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/**
 * Conversão entre as datas do banco (sem fuso, no horário do servidor) e as
 * trocadas com o app (ISO 8601 com fuso).
 */
public final class DataHora {

    private DataHora() {
    }

    /** Lê uma data ISO 8601. Sem fuso, assume que já está no horário do servidor. */
    public static LocalDateTime ler(String texto) {
        try {
            return doAparelho(OffsetDateTime.parse(texto));
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(texto);
            } catch (DateTimeParseException semFuso) {
                throw new RegraDeNegocioException("Data inválida: use o formato 2026-01-31T12:00:00Z.");
            }
        }
    }

    public static LocalDateTime doAparelho(OffsetDateTime data) {
        return data == null ? null : data.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
    }

    /** Devolve a data em UTC, terminada em Z. */
    public static String emUtc(LocalDateTime data) {
        return data == null ? null : data.atZone(ZoneId.systemDefault()).toInstant().toString();
    }
}
