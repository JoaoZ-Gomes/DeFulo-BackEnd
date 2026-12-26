package com.defulo.api.features.inspecao.service;

import com.defulo.api.features.inspecao.dto.request.InspecaoSyncRequestDTO;
import com.defulo.api.features.inspecao.dto.response.InspecaoResponseDTO;
import com.defulo.api.features.inspecao.dto.response.InspecaoSyncResponseDTO;
import com.defulo.api.features.inspecao.mapper.InspecaoMapper;
import com.defulo.api.features.inspecao.model.EstagioFenologico;
import com.defulo.api.features.inspecao.model.InspecaoCampo;
import com.defulo.api.features.inspecao.model.NivelInfestacao;
import com.defulo.api.features.inspecao.repository.InspecaoRepository;
import com.defulo.api.features.safra.service.SafraService;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.infrastructure.exception.ErrorHandler;
import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import com.defulo.api.infrastructure.security.AuthorizationService;
import com.defulo.api.infrastructure.storage.FileStorageService;
import com.defulo.api.infrastructure.sync.service.RegistroDeExclusoes;
import com.defulo.api.infrastructure.tempo.DataHora;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/** Laudos de inspeção fitossanitária. Só o engenheiro registra, e ele é o responsável. */
@Slf4j
@Service
@RequiredArgsConstructor
public class InspecaoService {

    private final InspecaoRepository inspecaoRepository;
    private final TalhaoRepository talhaoRepository;
    private final InspecaoMapper mapper;
    private final AuthorizationService authorizationService;
    private final FileStorageService fileStorageService;
    private final SafraService safraService;
    private final RegistroDeExclusoes exclusoes;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transacao;

    /** Registra cada laudo em transação própria: um item com erro não desfaz os outros. */
    public List<InspecaoSyncResponseDTO> sincronizarLote(List<InspecaoSyncRequestDTO> dtos) {
        authorizationService.exigirPerfil(Perfil.ENGENHEIRO);
        return dtos.stream().map(this::registrarIsolado).toList();
    }

    private InspecaoSyncResponseDTO registrarIsolado(InspecaoSyncRequestDTO dto) {
        try {
            return transacao.execute(status -> registrar(dto));
        } catch (RegraDeNegocioException | RecursoNaoEncontradoException | AccessDeniedException e) {
            log.warn("Inspeção {} recusada: {}", dto.localId(), e.getMessage());
            return InspecaoSyncResponseDTO.erro(dto.localId(), e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.error("Inspeção {} violou uma restrição do banco", dto.localId(), e);
            return InspecaoSyncResponseDTO.erro(dto.localId(), ErrorHandler.mensagemDeIntegridade(e));
        } catch (RuntimeException e) {
            log.error("Erro inesperado na inspeção {}", dto.localId(), e);
            return InspecaoSyncResponseDTO.erro(dto.localId(), "Erro interno ao processar a inspeção");
        }
    }

    /** Registra um laudo. Reenviar o mesmo localId devolve o laudo já existente. */
    @Transactional
    public InspecaoSyncResponseDTO registrar(InspecaoSyncRequestDTO dto) {
        authorizationService.exigirPerfil(Perfil.ENGENHEIRO);

        Talhao talhao = buscarTalhao(dto.talhaoId());
        authorizationService.exigirAcessoATalhao(talhao);
        if (!talhao.getFazenda().getId().equals(dto.fazendaId())) {
            throw new RegraDeNegocioException("O talhão informado não pertence à fazenda informada.");
        }

        Optional<InspecaoCampo> existente = inspecaoRepository.findByLocalId(dto.localId());
        if (existente.isPresent()) {
            return InspecaoSyncResponseDTO.jaExiste(dto.localId(), existente.get().getId());
        }

        InspecaoCampo inspecao = new InspecaoCampo();
        inspecao.setLocalId(dto.localId());
        inspecao.setDeviceId(dto.deviceId());
        inspecao.setTalhao(talhao);
        inspecao.setFazenda(talhao.getFazenda());
        inspecao.setEngenheiro(authorizationService.getUsuarioAutenticado());
        inspecao.setEstagioFenologico(
                lerEnum(EstagioFenologico.class, dto.estagioFenologico(), "Estágio fenológico"));
        inspecao.setNivelInfestacao(lerEnum(NivelInfestacao.class, dto.nivelInfestacao(), "Nível de infestação"));
        inspecao.setPragas(objectMapper.writeValueAsString(dto.pragas() != null ? dto.pragas() : List.of()));
        inspecao.setObservacoesTecnicas(dto.observacoesTecnicas());
        inspecao.setRecomendacaoManejo(dto.recomendacaoManejo());
        inspecao.setLatitude(dto.latitude());
        inspecao.setLongitude(dto.longitude());
        inspecao.setAmostragens(dto.amostragens());
        inspecao.setSafra(safraService.paraRegistro(talhao, dto.safraId()));
        inspecao.setDataInspecao(
                dto.createdAt() != null ? DataHora.doAparelho(dto.createdAt()) : LocalDateTime.now());
        if (dto.fotoBase64() != null && !dto.fotoBase64().isBlank()) {
            inspecao.setFotoUrl(
                    fileStorageService.salvarImagemBase64(dto.fotoBase64(), "inspecoes", dto.localId()));
        }

        Long id = inspecaoRepository.save(inspecao).getId();
        if (inspecao.getNivelInfestacao().exigeAcaoImediata()) {
            log.warn("Nível de ação na inspeção {} | talhão={} nível={}",
                    id, talhao.getId(), inspecao.getNivelInfestacao());
        }
        return InspecaoSyncResponseDTO.sucesso(dto.localId(), id);
    }

    @Transactional
    public Long atualizar(Long id, String observacoesTecnicas, String recomendacaoManejo) {
        InspecaoCampo inspecao = buscarDoResponsavel(id);
        if (observacoesTecnicas != null) {
            inspecao.setObservacoesTecnicas(observacoesTecnicas);
        }
        if (recomendacaoManejo != null) {
            inspecao.setRecomendacaoManejo(recomendacaoManejo);
        }
        return inspecaoRepository.save(inspecao).getId();
    }

    @Transactional
    public void excluir(Long id) {
        InspecaoCampo inspecao = buscarDoResponsavel(id);
        exclusoes.registrar(inspecao);
        inspecaoRepository.delete(inspecao);
    }

    @Transactional(readOnly = true)
    public Page<InspecaoResponseDTO> listarPorTalhao(Long talhaoId, Pageable pageable) {
        authorizationService.exigirPerfil(Perfil.ENGENHEIRO);
        authorizationService.exigirAcessoATalhao(buscarTalhao(talhaoId));
        return inspecaoRepository.findByTalhaoId(talhaoId, pageable).map(mapper::toResponseDTO);
    }

    private Talhao buscarTalhao(Long id) {
        return talhaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Talhão não encontrado com o ID: " + id));
    }

    /** O laudo é assinado: só quem o fez pode mudar ou excluir. */
    private InspecaoCampo buscarDoResponsavel(Long id) {
        InspecaoCampo inspecao = inspecaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inspeção não encontrada com o ID: " + id));
        if (!inspecao.getEngenheiro().getId().equals(authorizationService.getUsuarioAutenticado().getId())) {
            throw new AccessDeniedException("Só o engenheiro responsável pode alterar esta inspeção.");
        }
        return inspecao;
    }

    /** O app envia ENCHIMENTOGRAOS, sem separador, então compara só as letras. */
    private static <E extends Enum<E>> E lerEnum(Class<E> tipo, String texto, String campo) {
        String letras = texto.toUpperCase(Locale.ROOT).replaceAll("[ _]", "");
        for (E valor : tipo.getEnumConstants()) {
            if (valor.name().replace("_", "").equals(letras)) {
                return valor;
            }
        }
        throw new RegraDeNegocioException(campo + " inválido: " + texto);
    }
}
