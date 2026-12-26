package com.defulo.api.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.infrastructure.exception.InvalidTokenException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class TokenServiceTests {

    private static final String CHAVE = Base64.getEncoder().encodeToString(new byte[48]);

    @Test
    void tokenDuraDuasHorasEmQualquerFuso() {
        TimeZone original = TimeZone.getDefault();
        try {
            for (String fuso : new String[] {"UTC", "America/Sao_Paulo", "Asia/Tokyo"}) {
                TimeZone.setDefault(TimeZone.getTimeZone(fuso));
                String conteudo = new TokenService(CHAVE).gerarToken(usuario()).split("\\.")[1];
                long exp = new ObjectMapper().readTree(Base64.getUrlDecoder().decode(conteudo)).get("exp").asLong();
                assertThat(Duration.between(Instant.now(), Instant.ofEpochSecond(exp)))
                        .as(fuso).isBetween(Duration.ofMinutes(119), Duration.ofMinutes(121));
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    void recusaTokenAdulteradoOuDeOutraChave() {
        byte[] outra = new byte[48];
        outra[0] = 1;
        String alheio = new TokenService(Base64.getEncoder().encodeToString(outra)).gerarToken(usuario());
        TokenService service = new TokenService(CHAVE);

        assertThatThrownBy(() -> service.getSubject(alheio)).isInstanceOf(InvalidTokenException.class);
        assertThatThrownBy(() -> service.getSubject("lixo")).isInstanceOf(InvalidTokenException.class);
        assertThatThrownBy(() -> service.getSubject(null)).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void naoSobeComChaveFraca() {
        assertThatThrownBy(() -> new TokenService("Y3VydGE=")).isInstanceOf(RuntimeException.class);
    }

    private static Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setEmail("pessoa@teste.local");
        return usuario;
    }
}
