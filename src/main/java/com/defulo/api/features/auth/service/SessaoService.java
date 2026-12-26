package com.defulo.api.features.auth.service;

import com.defulo.api.features.auth.dto.LoginRequest;
import com.defulo.api.features.auth.dto.LoginResponse;
import com.defulo.api.features.auth.dto.TokenRefreshRequest;
import com.defulo.api.features.auth.dto.TokenRefreshResponse;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.exception.InvalidTokenException;
import com.defulo.api.infrastructure.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

/** Login, renovação de token e saída. */
@Service
@RequiredArgsConstructor
public class SessaoService {

    private final AuthenticationManager manager;
    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;
    private final LimitadorDeLogin limitador;
    private final SessoesDoApp sessoes;

    public LoginResponse entrar(LoginRequest dto, String ip) {
        limitador.exigirLiberado(dto.email(), ip);
        Usuario usuario;
        try {
            var credenciais = new UsernamePasswordAuthenticationToken(dto.email(), dto.senha());
            usuario = (Usuario) manager.authenticate(credenciais).getPrincipal();
        } catch (BadCredentialsException e) {
            limitador.registrarErro(dto.email(), ip);
            throw e;
        }
        limitador.limpar(dto.email(), ip);
        return new LoginResponse(tokenService.gerarToken(usuario), sessoes.abrir(usuario), usuario.getId(), usuario.getNome(),
                usuario.getEmail(), usuario.getPerfil());
    }

    public TokenRefreshResponse renovar(TokenRefreshRequest dto) {
        Usuario usuario = dto.refreshToken() != null
                ? sessoes.usar(dto.refreshToken())
                : donoDoToken(dto.token());
        return new TokenRefreshResponse(tokenService.gerarToken(usuario));
    }

    public void sair(String refreshToken) {
        sessoes.encerrar(refreshToken);
    }

    private Usuario donoDoToken(String token) {
        return usuarioRepository.findByEmail(tokenService.getSubject(token))
                .filter(Usuario::isEnabled)
                .orElseThrow(() -> new InvalidTokenException("Token JWT inválido ou expirado!"));
    }
}
