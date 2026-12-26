package com.defulo.api.features.rtv.service;

import com.defulo.api.features.rtv.dto.request.RtvCreateRequestDTO;
import com.defulo.api.features.rtv.dto.request.RtvUpdateRequestDTO;
import com.defulo.api.features.rtv.dto.response.RtvResponseDTO;
import com.defulo.api.features.rtv.mapper.RtvMapper;
import com.defulo.api.features.rtv.model.Rtv;
import com.defulo.api.features.rtv.repository.RtvRepository;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.service.ValidadorCadastroUsuario;
import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de RTV com regras de negócio.
 *
 * Regras:
 *  - Email deve ser único no sistema.
 *  - CPF deve ser único se informado.
 *  - Senha armazenada com hash BCrypt.
 *  - Email, CPF e senha não são alteráveis via endpoint de atualização.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class RtvService {

    private final RtvRepository repository;
    private final ValidadorCadastroUsuario validador;
    private final AuthorizationService authorizationService;
    private final RtvMapper mapper;
    private final PasswordEncoder passwordEncoder;

    // ─── CREATE ──────────────────────────────────────────────────────────────

    public RtvResponseDTO salvar(RtvCreateRequestDTO dto) {
        validador.exigirInedito(dto.email(), dto.cpf());

        Rtv entity = mapper.toEntity(dto);
        entity.setSenha(passwordEncoder.encode(dto.senha()));

        return mapper.toResponseDTO(repository.save(entity));
    }

    // ─── READ ─────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public RtvResponseDTO buscarPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        return repository.findById(id)
                .map(mapper::toResponseDTO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("RTV não encontrado com o ID: " + id));
    }

    @Transactional(readOnly = true)
    public Page<RtvResponseDTO> buscarTodos(Pageable pageable) {
        authorizationService.exigirPerfil(Perfil.ADM);
        return repository.findAll(pageable).map(mapper::toResponseDTO);
    }

    // ─── UPDATE ───────────────────────────────────────────────────────────────

    public RtvResponseDTO atualizar(Long id, RtvUpdateRequestDTO dto) {
        authorizationService.exigirAdminOuProprio(id);
        Rtv rtv = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("RTV não encontrado com o ID: " + id));

        if (dto.nome()       != null) rtv.setNome(dto.nome());
        if (dto.telefone()   != null) rtv.setTelefone(dto.telefone());
        if (dto.regiao()     != null) rtv.setRegiao(dto.regiao());
        if (dto.codigoRtv()  != null) rtv.setCodigoRtv(dto.codigoRtv());

        return mapper.toResponseDTO(repository.save(rtv));
    }

    // ─── DELETE ───────────────────────────────────────────────────────────────

    public void excluirPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        if (!repository.existsById(id)) {
            throw new RecursoNaoEncontradoException("RTV não encontrado com o ID: " + id);
        }
        repository.deleteById(id);
    }
}
