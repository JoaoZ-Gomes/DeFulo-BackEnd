package com.defulo.api.infrastructure.exception;

/** Limite de tentativas atingido. Resulta em HTTP 429 Too Many Requests. */
public class MuitasTentativasException extends RuntimeException {

    public MuitasTentativasException(String mensagem) {
        super(mensagem);
    }
}
