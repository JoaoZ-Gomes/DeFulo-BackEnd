package com.defulo.api.features.usuario.service;

import com.defulo.api.features.inspecao.repository.InspecaoRepository;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.features.usuario.dto.request.UsuarioCreateRequestDTO;
import com.defulo.api.features.usuario.dto.request.UsuarioUpdateRequestDTO;
import com.defulo.api.features.usuario.dto.response.UsuarioResponseDTO;
import com.defulo.api.features.usuario.mapper.UsuarioMapper;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.StatusCadastro;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import com.defulo.api.infrastructure.security.AuthorizationService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UsuarioService {

    private final UsuarioRepository repository;
    private final TalhaoRepository talhaoRepository;
    private final InspecaoRepository inspecaoRepository;
    private final UsuarioMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final ValidadorCadastroUsuario validador;
    private final AuthorizationService authorizationService;

    /** Cria usuários administrativos. Produtor, RTV e engenheiro têm cadastro próprio. */
    public UsuarioResponseDTO salvar(UsuarioCreateRequestDTO dto) {
        authorizationService.exigirPerfil(Perfil.ADM);
        switch (dto.perfil()) {
            case PRODUTOR, RTV, ENGENHEIRO -> throw new RegraDeNegocioException(
                    "Cadastre produtores, RTVs e engenheiros pelo endpoint específico de cada um.");
            case ADM, GESTOR, PREFEITURA -> validador.exigirInedito(dto.email(), dto.cpf());
        }

        Usuario usuario = mapper.toEntity(dto);
        usuario.setSenha(passwordEncoder.encode(dto.senha()));
        vincularTalhao(usuario, dto.talhaoId());
        return mapper.toResponseDTO(repository.save(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        return mapper.toResponseDTO(buscarEntidade(id));
    }

    /** Lista todos os usuários ou, se informado, só os que estão no status pedido. */
    @Transactional(readOnly = true)
    public Page<UsuarioResponseDTO> buscarTodos(StatusCadastro status, Pageable pageable) {
        authorizationService.exigirPerfil(Perfil.ADM);
        Page<Usuario> usuarios = status == null
                ? repository.findAll(pageable)
                : repository.findByStatusCadastro(status, pageable);
        return usuarios.map(mapper::toResponseDTO);
    }

    public UsuarioResponseDTO atualizar(Long id, UsuarioUpdateRequestDTO dto) {
        authorizationService.exigirAdminOuProprio(id);
        Usuario usuario = buscarEntidade(id);

        if (dto.nome() != null) {
            usuario.setNome(dto.nome());
        }
        if (dto.telefone() != null) {
            usuario.setTelefone(dto.telefone());
        }
        if (dto.crea() != null) {
            if (usuario.getPerfil() != Perfil.ENGENHEIRO) {
                throw new RegraDeNegocioException("Só engenheiros têm CREA.");
            }
            usuario.setCrea(dto.crea().isBlank() ? null : dto.crea().trim());
        }
        if (dto.talhaoId() != null && !dto.talhaoId().equals(usuario.getTalhaoId())) {
            // O talhão define o que o RTV pode acessar, então só o administrador escolhe.
            authorizationService.exigirPerfil(Perfil.ADM);
            vincularTalhao(usuario, dto.talhaoId());
        }
        repository.saveAndFlush(usuario);
        if (dto.nome() != null || dto.crea() != null) {
            // Os laudos levam o nome e o CREA; assim os aparelhos os recebem de novo.
            inspecaoRepository.marcarAtualizadas(id, LocalDateTime.now());
        }
        return mapper.toResponseDTO(usuario);
    }

    public UsuarioResponseDTO aprovar(Long id) {
        authorizationService.exigirPerfil(Perfil.ADM);
        Usuario usuario = buscarEntidade(id);
        usuario.setStatusCadastro(StatusCadastro.APROVADO);
        return mapper.toResponseDTO(repository.save(usuario));
    }

    public void excluirPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        repository.delete(buscarEntidade(id));
    }

    private void vincularTalhao(Usuario usuario, Long talhaoId) {
        if (talhaoId != null && !talhaoRepository.existsById(talhaoId)) {
            throw new RecursoNaoEncontradoException("Talhão não encontrado com o ID: " + talhaoId);
        }
        usuario.setTalhaoId(talhaoId);
    }

    private Usuario buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com o ID: " + id));
    }
}
