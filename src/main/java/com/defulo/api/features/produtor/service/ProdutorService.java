package com.defulo.api.features.produtor.service;

import com.defulo.api.features.fazenda.repository.FazendaRepository;
import com.defulo.api.features.produtor.dto.request.ProdutorCreateRequestDTO;
import com.defulo.api.features.produtor.dto.request.ProdutorUpdateRequestDTO;
import com.defulo.api.features.produtor.dto.response.ProdutorResponseDTO;
import com.defulo.api.features.produtor.mapper.ProdutorMapper;
import com.defulo.api.features.produtor.model.Produtor;
import com.defulo.api.features.produtor.repository.ProdutorRepository;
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
 * Serviço de Produtor com regras de negócio.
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
public class ProdutorService {

    private final ProdutorRepository repository;
    private final ValidadorCadastroUsuario validador;
    private final AuthorizationService authorizationService;
    private final FazendaRepository fazendaRepository;
    private final ProdutorMapper mapper;
    private final PasswordEncoder passwordEncoder;

    // ─── CREATE ──────────────────────────────────────────────────────────────

    public ProdutorResponseDTO salvar(ProdutorCreateRequestDTO dto) {
        validador.exigirInedito(dto.email(), dto.cpf());

        Produtor entity = mapper.toEntity(dto);
        entity.setSenha(passwordEncoder.encode(dto.senha()));

        return mapper.toResponseDTO(repository.save(entity));
    }

    // ─── READ ─────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public ProdutorResponseDTO buscarPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        return repository.findById(id)
                .map(mapper::toResponseDTO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produtor não encontrado com o ID: " + id));
    }

    @Transactional(readOnly = true)
    public Page<ProdutorResponseDTO> buscarTodos(Pageable pageable) {
        authorizationService.exigirPerfil(Perfil.ADM);
        return repository.findAll(pageable).map(mapper::toResponseDTO);
    }

    // ─── UPDATE ───────────────────────────────────────────────────────────────

    public ProdutorResponseDTO atualizar(Long id, ProdutorUpdateRequestDTO dto) {
        authorizationService.exigirAdminOuProprio(id);
        Produtor produtor = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produtor não encontrado com o ID: " + id));

        if (dto.nome()        != null) produtor.setNome(dto.nome());
        if (dto.telefone()    != null) produtor.setTelefone(dto.telefone());
        if (dto.propriedade() != null) produtor.setPropriedade(dto.propriedade());
        if (dto.areaTotal()   != null) produtor.setAreaTotal(dto.areaTotal());

        return mapper.toResponseDTO(repository.save(produtor));
    }

    // ─── DELETE ───────────────────────────────────────────────────────────────

    public void excluirPorId(Long id) {
        authorizationService.exigirAdminOuProprio(id);
        if (!repository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Produtor não encontrado com o ID: " + id);
        }

        long totalFazendas = fazendaRepository.countByProdutorId(id);
        if (totalFazendas > 0) {
            throw new RegraDeNegocioException(
                    "Não é possível excluir este produtor pois ele possui " + totalFazendas
                            + " fazenda(s) cadastrada(s). Exclua ou transfira as fazendas primeiro.");
        }

        repository.deleteById(id);
    }
}
