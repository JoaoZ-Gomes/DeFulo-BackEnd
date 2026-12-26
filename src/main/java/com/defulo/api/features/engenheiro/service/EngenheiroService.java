package com.defulo.api.features.engenheiro.service;

import com.defulo.api.features.engenheiro.dto.request.EngenheiroCreateRequestDTO;
import com.defulo.api.features.engenheiro.dto.request.EngenheiroUpdateRequestDTO;
import com.defulo.api.features.engenheiro.dto.response.EngenheiroResponseDTO;
import com.defulo.api.features.engenheiro.mapper.EngenheiroMapper;
import com.defulo.api.features.engenheiro.model.Engenheiro;
import com.defulo.api.features.engenheiro.repository.EngenheiroRepository;
import com.defulo.api.features.inspecao.repository.InspecaoRepository;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.service.ValidadorCadastroUsuario;
import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import com.defulo.api.infrastructure.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de Engenheiro Agrônomo com regras de negócio.
 *
 * Regras:
 *  - Email deve ser único no sistema (verificado na tabela usuarios).
 *  - CPF deve ser único se informado.
 *  - Senha é armazenada com hash BCrypt.
 *  - Email, CPF e senha não são alteráveis via endpoint de atualização.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class EngenheiroService {

    private final EngenheiroRepository engenheiroRepository;
    private final ValidadorCadastroUsuario validador;
    private final AuthorizationService authorizationService;
    private final InspecaoRepository inspecaoRepository;
    private final EngenheiroMapper mapper;
    private final PasswordEncoder passwordEncoder;

    // ─── CREATE ──────────────────────────────────────────────────────────────

    public EngenheiroResponseDTO salvar(EngenheiroCreateRequestDTO dto) {
        validador.exigirInedito(dto.email(), dto.cpf());

        Engenheiro engenheiro = mapper.toEntity(dto);
        engenheiro.setSenha(passwordEncoder.encode(dto.senha()));

        return mapper.toResponseDTO(engenheiroRepository.save(engenheiro));
    }

    // ─── READ ─────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public EngenheiroResponseDTO buscarPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        return engenheiroRepository.findById(id)
                .map(mapper::toResponseDTO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Engenheiro não encontrado com o ID: " + id));
    }

    @Transactional(readOnly = true)
    public Page<EngenheiroResponseDTO> buscarTodos(Pageable pageable) {
        authorizationService.exigirPerfil(Perfil.ADM);
        return engenheiroRepository.findAll(pageable).map(mapper::toResponseDTO);
    }

    // ─── UPDATE ───────────────────────────────────────────────────────────────

    public EngenheiroResponseDTO atualizar(Long id, EngenheiroUpdateRequestDTO dto) {
        authorizationService.exigirAdminOuProprio(id);
        Engenheiro engenheiro = engenheiroRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Engenheiro não encontrado com o ID: " + id));

        mapper.updateEntityFromDTO(dto, engenheiro);
        return mapper.toResponseDTO(engenheiroRepository.save(engenheiro));
    }

    // ─── DELETE ───────────────────────────────────────────────────────────────

    public void excluirPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        if (!engenheiroRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Engenheiro não encontrado com o ID: " + id);
        }

        long totalInspecoes = inspecaoRepository.countByEngenheiroId(id);
        if (totalInspecoes > 0) {
            throw new RegraDeNegocioException(
                    "Não é possível excluir este engenheiro pois ele possui " + totalInspecoes
                            + " inspeção(ões) de campo registrada(s).");
        }

        engenheiroRepository.deleteById(id);
    }
}
