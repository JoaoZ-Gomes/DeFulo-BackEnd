package com.defulo.api.features.safra.service;

import com.defulo.api.features.safra.dto.request.SafraRequestDTO;
import com.defulo.api.features.safra.model.Safra;
import com.defulo.api.features.safra.repository.SafraRepository;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import com.defulo.api.infrastructure.security.AuthorizationService;
import com.defulo.api.infrastructure.sync.service.RegistroDeExclusoes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Safras do talhão. Quem pode registrar eventos no talhão também cuida das safras dele. */
@Service
@RequiredArgsConstructor
@Transactional
public class SafraService {

    private final SafraRepository repository;
    private final TalhaoRepository talhaoRepository;
    private final AuthorizationService authorizationService;
    private final RegistroDeExclusoes exclusoes;

    public Long criar(SafraRequestDTO dto) {
        Talhao talhao = talhaoRepository.findById(dto.talhaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Talhão não encontrado com o ID: " + dto.talhaoId()));
        Safra safra = new Safra();
        safra.setTalhao(talhao);
        return salvar(safra, dto);
    }

    /** Troca todos os dados, menos o talhão. Sem data de encerramento, a safra volta a ficar aberta. */
    public Long atualizar(Long id, SafraRequestDTO dto) {
        return salvar(buscarEntidade(id), dto);
    }

    /** Eventos e laudos continuam no talhão, sem safra. */
    public void excluir(Long id) {
        Safra safra = buscarEntidade(id);
        authorizationService.exigirAcessoATalhao(safra.getTalhao());
        exclusoes.registrar(safra);
        repository.delete(safra);
    }

    /**
     * Safra em que entra um evento ou laudo novo do talhão: a informada pelo app ou, sem ela, a que
     * estiver aberta. Uma safra já excluída não impede o registro.
     */
    @Transactional(readOnly = true)
    public Safra paraRegistro(Talhao talhao, Long safraId) {
        Safra informada = safraId == null ? null : repository.findById(safraId).orElse(null);
        if (informada == null) {
            return repository.findByTalhaoIdAndEncerradaEmIsNull(talhao.getId()).orElse(null);
        }
        if (!informada.getTalhao().getId().equals(talhao.getId())) {
            throw new RegraDeNegocioException("A safra informada não é deste talhão.");
        }
        return informada;
    }

    private Long salvar(Safra safra, SafraRequestDTO dto) {
        Talhao talhao = safra.getTalhao();
        authorizationService.exigirAcessoATalhao(talhao);
        validar(safra, dto);

        safra.setCultura(dto.cultura());
        safra.setCultivar(dto.cultivar());
        safra.setDataPlantio(dto.dataPlantio());
        safra.setAreaHa(dto.areaHa());
        safra.setEncerradaEm(dto.encerradaEm());
        safra.setProducaoKg(dto.encerradaEm() != null ? dto.producaoKg() : null);
        if (dto.encerradaEm() == null) {
            talhao.setCultura(dto.cultura());
        }
        return repository.save(safra).getId();
    }

    private void validar(Safra safra, SafraRequestDTO dto) {
        if (dto.encerradaEm() == null) {
            repository.findByTalhaoIdAndEncerradaEmIsNull(safra.getTalhao().getId())
                    .filter(aberta -> !aberta.getId().equals(safra.getId()))
                    .ifPresent(aberta -> {
                        throw new RegraDeNegocioException(
                                "Este talhão já tem uma safra aberta. Encerre a anterior primeiro.");
                    });
            return;
        }
        if (dto.producaoKg() == null) {
            throw new RegraDeNegocioException("Informe o total colhido para encerrar a safra.");
        }
        if (dto.encerradaEm().isBefore(dto.dataPlantio())) {
            throw new RegraDeNegocioException("A safra não pode ser encerrada antes do plantio.");
        }
    }

    private Safra buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Safra não encontrada com o ID: " + id));
    }
}
