package com.defulo.api.infrastructure.security;

import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.infrastructure.exception.InvalidTokenException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Gera e valida os tokens JWT da API. */
@Service
public class TokenService {

    private static final Duration VALIDADE = Duration.ofHours(2);

    private final SecretKey chave;

    /** Chave em base64 com pelo menos 32 bytes; se for menor, a aplicação não sobe. */
    public TokenService(@Value("${api.security.token.secret}") String secret) {
        this.chave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    public String gerarToken(Usuario usuario) {
        return Jwts.builder()
                .issuer("DeFulo API")
                .subject(usuario.getEmail())
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plus(VALIDADE)))
                .signWith(chave, Jwts.SIG.HS256)
                .compact();
    }

    public String getSubject(String tokenJWT) {
        return ler(tokenJWT).getSubject();
    }

    /** Confere a assinatura e a validade e devolve o conteúdo do token. */
    Claims ler(String tokenJWT) {
        try {
            return Jwts.parser()
                    .verifyWith(chave)
                    .build()
                    .parseSignedClaims(tokenJWT)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new InvalidTokenException("Token JWT inválido ou expirado!");
        }
    }
}
