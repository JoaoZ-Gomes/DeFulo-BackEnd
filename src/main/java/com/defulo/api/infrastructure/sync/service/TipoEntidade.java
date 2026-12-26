package com.defulo.api.infrastructure.sync.service;

import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import java.util.Locale;

/** Entidades que o app sincroniza. */
enum TipoEntidade {
    FAZENDA,
    TALHAO,
    SAFRA,
    EVENTO,
    INSPECAO,
    /** Nome usado pelo app para a inspeção. */
    INSPECAO_FITOSSANITARIA;

    static TipoEntidade de(String texto) {
        try {
            return valueOf(texto.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new RegraDeNegocioException("Tipo de entidade desconhecido: " + texto);
        }
    }
}
