package com.defulo.api.infrastructure.security;

import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.exception.InvalidTokenException;
import io.jsonwebtoken.Claims;
import java.util.Date;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Descobre de quem é um token de acesso, se ele ainda vale. */
@Component
@RequiredArgsConstructor
public class DonoDoToken {

    private final TokenService tokenService;
    private final UsuarioRepository repository;

    public Usuario buscar(String token) {
        Claims conteudo = tokenService.ler(token);
        return repository.findByEmail(conteudo.getSubject())
                .filter(Usuario::isEnabled)
                .filter(usuario -> emitidoComASenhaAtual(conteudo.getIssuedAt(), usuario))
                .orElseThrow(() -> new InvalidTokenException("Token JWT inválido ou expirado!"));
    }

    private static boolean emitidoComASenhaAtual(Date emissao, Usuario usuario) {
        return usuario.getSenhaAlteradaEm() == null
                || emissao != null && !emissao.toInstant().isBefore(usuario.getSenhaAlteradaEm());
    }
}
