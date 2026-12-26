package com.defulo.api.features.auth.service;

import com.defulo.api.features.auth.dto.TrocaDeSenhaRequest;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import com.defulo.api.infrastructure.security.AuthorizationService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Troca a senha de quem está conectado e desconecta os outros aparelhos. */
@Service
@RequiredArgsConstructor
@Transactional
public class TrocaDeSenhaService {

    private final AuthorizationService authorizationService;
    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final LimitadorDeLogin limitador;
    private final SessoesDoApp sessoes;

    public void trocar(TrocaDeSenhaRequest dto, String ip) {
        Usuario usuario = authorizationService.getUsuarioAutenticado();
        limitador.exigirLiberado(usuario.getEmail(), ip);
        if (!passwordEncoder.matches(dto.senhaAtual(), usuario.getSenha())) {
            limitador.registrarErro(usuario.getEmail(), ip);
            // 400, e não 401: a sessão continua válida, só a senha digitada está errada.
            throw new RegraDeNegocioException("A senha atual está incorreta.");
        }
        limitador.limpar(usuario.getEmail(), ip);

        usuario.setSenha(passwordEncoder.encode(dto.novaSenha()));
        // O token guarda a emissão em segundos; com a mesma precisão, o emitido logo após a troca vale.
        usuario.setSenhaAlteradaEm(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        repository.save(usuario);
        sessoes.encerrarOutras(usuario.getId(), dto.refreshToken());
    }
}
