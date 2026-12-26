package com.defulo.api.features.auth.service;

import com.defulo.api.infrastructure.exception.MuitasTentativasException;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Bloqueia por alguns minutos o login de um email que errou a senha várias vezes.
 * A contagem fica em memória: vale por instância e zera quando a API reinicia.
 */
@Component
public class LimitadorDeLogin {

    private static final int MAXIMO_DE_ERROS = 5;
    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final int LIMPAR_ACIMA_DE = 10_000;

    private final Map<String, Erros> errosPorChave = new ConcurrentHashMap<>();

    public void exigirLiberado(String email, String ip) {
        Erros erros = errosPorChave.get(chave(email, ip));
        if (erros != null && !erros.expirou() && erros.total() >= MAXIMO_DE_ERROS) {
            throw new MuitasTentativasException("Muitas tentativas de login. Aguarde alguns minutos.");
        }
    }

    public void registrarErro(String email, String ip) {
        if (errosPorChave.size() > LIMPAR_ACIMA_DE) {
            errosPorChave.values().removeIf(Erros::expirou);
        }
        errosPorChave.merge(chave(email, ip), new Erros(1, Instant.now()),
                (atual, novo) -> atual.expirou() ? novo : new Erros(atual.total() + 1, atual.inicio()));
    }

    public void limpar(String email, String ip) {
        errosPorChave.remove(chave(email, ip));
    }

    private static String chave(String email, String ip) {
        return email.toLowerCase(Locale.ROOT) + "|" + ip;
    }

    private record Erros(int total, Instant inicio) {
        boolean expirou() {
            return inicio.plus(JANELA).isBefore(Instant.now());
        }
    }
}
