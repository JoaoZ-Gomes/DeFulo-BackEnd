package com.defulo.api.infrastructure.security;

import com.defulo.api.features.usuario.model.Usuario;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    private final DonoDoToken donoDoToken;
    private final HandlerExceptionResolver resolver;

    public SecurityFilter(DonoDoToken donoDoToken,
                          @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.donoDoToken = donoDoToken;
        this.resolver = resolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String tokenJWT = recuperarToken(request);

            if (tokenJWT != null) {
                Usuario usuario = donoDoToken.buscar(tokenJWT);

                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            resolver.resolveException(request, response, null, ex);
            return; // Stop filter chain if authentication fails
        }

        filterChain.doFilter(request, response);
    }

    private String recuperarToken(HttpServletRequest request) {
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader != null) {
            return authorizationHeader.replace("Bearer ", "");
        }
        return null;
    }
}
