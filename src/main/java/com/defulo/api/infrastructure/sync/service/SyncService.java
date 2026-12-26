package com.defulo.api.infrastructure.sync.service;

import com.defulo.api.features.evento.dto.request.EventoCreateRequestDTO;
import com.defulo.api.features.evento.dto.request.EventoUpdateRequestDTO;
import com.defulo.api.features.evento.repository.EventoRepository;
import com.defulo.api.features.evento.service.EventoService;
import com.defulo.api.features.fazenda.dto.request.FazendaCreateRequestDTO;
import com.defulo.api.features.fazenda.dto.request.FazendaUpdateRequestDTO;
import com.defulo.api.features.fazenda.repository.FazendaRepository;
import com.defulo.api.features.fazenda.service.FazendaService;
import com.defulo.api.features.inspecao.dto.request.InspecaoSyncRequestDTO;
import com.defulo.api.features.inspecao.repository.InspecaoRepository;
import com.defulo.api.features.inspecao.service.InspecaoService;
import com.defulo.api.features.safra.dto.request.SafraRequestDTO;
import com.defulo.api.features.safra.repository.SafraRepository;
import com.defulo.api.features.safra.service.SafraService;
import com.defulo.api.features.talhao.dto.request.TalhaoCreateRequestDTO;
import com.defulo.api.features.talhao.dto.request.TalhaoUpdateRequestDTO;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.features.talhao.service.TalhaoService;
import com.defulo.api.infrastructure.exception.ErrorHandler;
import com.defulo.api.infrastructure.exception.RecursoNaoEncontradoException;
import com.defulo.api.infrastructure.exception.RegraDeNegocioException;
import com.defulo.api.infrastructure.sync.dto.SyncItemDTO;
import com.defulo.api.infrastructure.sync.dto.SyncItemResponseDTO;
import com.defulo.api.infrastructure.sync.dto.SyncPushRequestDTO;
import com.defulo.api.infrastructure.sync.dto.SyncPushResponseDTO;
import com.defulo.api.infrastructure.sync.dto.SyncStatusDTO;
import com.defulo.api.infrastructure.sync.model.SyncIdMapping;
import com.defulo.api.infrastructure.sync.repository.SyncIdMappingRepository;
import com.defulo.api.infrastructure.tempo.DataHora;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.repository.CrudRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Recebe as operações que o app fez offline (push).
 *
 * <p>Cada item vira uma chamada aos mesmos services usados pela API REST, com as mesmas
 * validações e permissões, e roda em transação própria: um item com erro não afeta os outros.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SyncService {

    /** Nestes campos, texto vazio é uma edição de verdade. */
    private static final Set<String> APAGAVEIS = Set.of("localizacao", "responsavel", "quantidadeInformada");

    private final FazendaService fazendaService;
    private final TalhaoService talhaoService;
    private final SafraService safraService;
    private final EventoService eventoService;
    private final InspecaoService inspecaoService;
    private final FazendaRepository fazendaRepository;
    private final TalhaoRepository talhaoRepository;
    private final SafraRepository safraRepository;
    private final EventoRepository eventoRepository;
    private final InspecaoRepository inspecaoRepository;
    private final SyncIdMappingRepository syncIdMappingRepository;
    private final TransactionTemplate transacao;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    // ─── PUSH ────────────────────────────────────────────────────────────────

    public SyncPushResponseDTO processPushSync(SyncPushRequestDTO request) {
        String syncId = UUID.randomUUID().toString();
        List<SyncItemResponseDTO> respostas = request.getItems().stream()
                .map(item -> processarItem(item, request.getDeviceId(), syncId))
                .toList();

        int sucessos = (int) respostas.stream().filter(r -> "SUCCESS".equals(r.getStatus())).count();
        SyncPushResponseDTO response = new SyncPushResponseDTO();
        response.setSyncId(syncId);
        response.setItems(respostas);
        response.setTotalProcessed(respostas.size());
        response.setSuccessCount(sucessos);
        response.setConflictCount(0);
        response.setErrorCount(respostas.size() - sucessos);

        log.info("Push {} concluído | itens={} sucesso={} erro={}",
                syncId, respostas.size(), sucessos, respostas.size() - sucessos);
        return response;
    }

    private SyncItemResponseDTO processarItem(SyncItemDTO item, String deviceId, String syncId) {
        SyncItemResponseDTO response = new SyncItemResponseDTO();
        try {
            exigirItemCompleto(item);
            response.setLocalId(item.getLocalId());
            response.setRemoteId(transacao.execute(status -> executar(item, deviceId, syncId)));
            response.setStatus("SUCCESS");
        } catch (RuntimeException e) {
            response.setLocalId(item != null ? item.getLocalId() : null);
            response.setStatus("ERROR");
            response.setErrorMessage(mensagemParaOCliente(e, response.getLocalId()));
        }
        return response;
    }

    private static void exigirItemCompleto(SyncItemDTO item) {
        if (item == null || vazio(item.getLocalId()) || vazio(item.getEntityType()) || vazio(item.getOperation())
                || vazio(item.getChecksum()) || item.getPayload() == null || item.getPayload().isEmpty()) {
            throw new RegraDeNegocioException("Dados inválidos ou incompletos");
        }
    }

    private Long executar(SyncItemDTO item, String deviceId, String syncId) {
        TipoEntidade tipo = TipoEntidade.de(item.getEntityType());
        return switch (item.getOperation().toUpperCase(Locale.ROOT)) {
            case "CREATE" -> criarUmaVez(tipo, item, deviceId, syncId);
            case "UPDATE" -> atualizar(tipo, item.getPayload());
            case "DELETE" -> {
                excluir(tipo, id(item.getPayload()));
                yield null;
            }
            default -> throw new RegraDeNegocioException("Operação desconhecida: " + item.getOperation());
        };
    }

    /** Se o app reenviar um CREATE já processado, devolve o ID criado da primeira vez. */
    private Long criarUmaVez(TipoEntidade tipo, SyncItemDTO item, String deviceId, String syncId) {
        Optional<SyncIdMapping> anterior = syncIdMappingRepository
                .findByLocalIdAndDeviceIdAndEntityType(item.getLocalId(), deviceId, tipo.name());
        if (anterior.isPresent()) {
            return anterior.get().getRemoteId();
        }

        Long remoteId = criar(tipo, item, deviceId);

        SyncIdMapping mapping = new SyncIdMapping();
        mapping.setLocalId(item.getLocalId());
        mapping.setRemoteId(remoteId);
        mapping.setEntityType(tipo.name());
        mapping.setDeviceId(deviceId);
        mapping.setSyncId(syncId);
        syncIdMappingRepository.save(mapping);
        return remoteId;
    }

    private Long criar(TipoEntidade tipo, SyncItemDTO item, String deviceId) {
        Map<String, Object> payload = new HashMap<>(item.getPayload());
        return switch (tipo) {
            case FAZENDA -> fazendaService.criar(ler(payload, FazendaCreateRequestDTO.class)).id();
            case TALHAO -> {
                resolverId(payload, "fazendaId", "fazendaLocalId", TipoEntidade.FAZENDA, deviceId);
                yield talhaoService.criar(ler(payload, TalhaoCreateRequestDTO.class)).id();
            }
            case SAFRA -> {
                resolverId(payload, "talhaoId", "talhaoLocalId", TipoEntidade.TALHAO, deviceId);
                yield safraService.criar(ler(payload, SafraRequestDTO.class));
            }
            case EVENTO -> {
                resolverId(payload, "talhaoId", "talhaoLocalId", TipoEntidade.TALHAO, deviceId);
                // O app permite evento sem descrição; na API ela é obrigatória.
                if (vazio(payload.get("descricao"))) {
                    payload.put("descricao", "Sem descrição");
                }
                // Vale a data em que o evento aconteceu, não a do envio.
                Object data = payload.get("data");
                yield eventoService.criar(ler(payload, EventoCreateRequestDTO.class),
                        data != null ? DataHora.ler(data.toString()) : LocalDateTime.now()).id();
            }
            case INSPECAO, INSPECAO_FITOSSANITARIA -> {
                resolverId(payload, "talhaoId", "talhaoLocalId", TipoEntidade.TALHAO, deviceId);
                resolverId(payload, "fazendaId", "fazendaLocalId", TipoEntidade.FAZENDA, deviceId);
                payload.put("localId", item.getLocalId());
                payload.put("deviceId", deviceId);
                payload.putIfAbsent("estagioFenologico", "VEGETATIVO");
                payload.putIfAbsent("nivelInfestacao", "AUSENTE");
                yield inspecaoService.registrar(ler(payload, InspecaoSyncRequestDTO.class)).remoteId();
            }
        };
    }

    private Long atualizar(TipoEntidade tipo, Map<String, Object> payload) {
        Long id = id(payload);
        // Campo vazio não apaga o valor que está no servidor.
        Map<String, Object> campos = payload.entrySet().stream()
                // Exceção: campos opcionais que a pessoa pode apagar no app.
                .filter(campo -> !vazio(campo.getValue())
                        || (APAGAVEIS.contains(campo.getKey()) && campo.getValue() != null))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        return switch (tipo) {
            case FAZENDA -> fazendaService.atualizar(id, ler(campos, FazendaUpdateRequestDTO.class)).id();
            case TALHAO -> talhaoService.atualizar(id, ler(campos, TalhaoUpdateRequestDTO.class)).id();
            // O app envia a safra inteira: campo ausente é campo apagado.
            case SAFRA -> safraService.atualizar(id, ler(campos, SafraRequestDTO.class));
            case EVENTO -> {
                String data = texto(campos, "data");
                yield eventoService.atualizar(id, ler(campos, EventoUpdateRequestDTO.class),
                        data != null ? DataHora.ler(data) : null).id();
            }
            case INSPECAO, INSPECAO_FITOSSANITARIA -> inspecaoService.atualizar(id,
                    texto(campos, "observacoesTecnicas"), texto(campos, "recomendacaoManejo"));
        };
    }

    private void excluir(TipoEntidade tipo, Long id) {
        switch (tipo) {
            case FAZENDA -> excluirSeExistir(fazendaRepository, fazendaService::excluir, id);
            case TALHAO -> excluirSeExistir(talhaoRepository, talhaoService::excluir, id);
            case SAFRA -> excluirSeExistir(safraRepository, safraService::excluir, id);
            case EVENTO -> excluirSeExistir(eventoRepository, eventoService::excluir, id);
            case INSPECAO, INSPECAO_FITOSSANITARIA ->
                excluirSeExistir(inspecaoRepository, inspecaoService::excluir, id);
        }
    }

    /** Reenvio de um DELETE já feito conta como sucesso: o registro não existe mais. */
    private static void excluirSeExistir(CrudRepository<?, Long> repository, Consumer<Long> excluir, Long id) {
        if (repository.existsById(id)) {
            excluir.accept(id);
        }
    }

    // ─── STATUS ──────────────────────────────────────────────────────────────

    /** Último lote que criou registros a partir deste aparelho. */
    @Transactional(readOnly = true)
    public SyncStatusDTO getSyncStatus(String deviceId) {
        SyncStatusDTO status = new SyncStatusDTO();
        status.setDeviceId(deviceId);
        syncIdMappingRepository.findFirstByDeviceIdOrderByCriadoEmDesc(deviceId).ifPresentOrElse(
                ultimo -> {
                    status.setLastSyncId(ultimo.getSyncId());
                    status.setLastSyncTimestamp(DataHora.emUtc(ultimo.getCriadoEm()));
                    status.setLastSyncStatus("DONE");
                },
                () -> {
                    status.setLastSyncStatus("NEVER");
                    status.setPendingItemsCount(0);
                });
        return status;
    }

    // ─── PAYLOAD ─────────────────────────────────────────────────────────────

    /** Converte o payload no DTO da API e aplica as mesmas validações do endpoint REST. */
    private <T> T ler(Map<String, Object> payload, Class<T> tipo) {
        T dto;
        try {
            dto = objectMapper.convertValue(payload, tipo);
        } catch (JacksonException | IllegalArgumentException e) {
            throw new RegraDeNegocioException("Payload com valor em formato inválido");
        }
        var violacoes = validator.validate(dto);
        if (!violacoes.isEmpty()) {
            throw new RegraDeNegocioException(violacoes.stream()
                    .map(v -> v.getMessage()).sorted().collect(Collectors.joining(" ")));
        }
        return dto;
    }

    /** Troca o ID local de um registro criado offline pelo ID do servidor. */
    private void resolverId(Map<String, Object> payload, String campo, String campoLocal,
                            TipoEntidade tipo, String deviceId) {
        Object localId = payload.get(campoLocal);
        if (payload.get(campo) != null || localId == null) {
            return;
        }
        payload.put(campo, syncIdMappingRepository
                .findByLocalIdAndDeviceIdAndEntityType(localId.toString(), deviceId, tipo.name())
                .map(SyncIdMapping::getRemoteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Mapeamento de " + campoLocal + " não encontrado: " + localId)));
    }

    private static Long id(Map<String, Object> payload) {
        try {
            return Long.valueOf(String.valueOf(payload.get("id")));
        } catch (NumberFormatException e) {
            throw new RegraDeNegocioException("Campo 'id' ausente ou inválido no payload");
        }
    }

    private static String texto(Map<String, Object> payload, String campo) {
        Object valor = payload.get(campo);
        return valor != null ? valor.toString() : null;
    }

    private static boolean vazio(Object valor) {
        return valor == null || (valor instanceof String texto && texto.isBlank());
    }

    /** Erros esperados explicam o motivo; os demais vão só para o log. */
    private static String mensagemParaOCliente(RuntimeException e, String localId) {
        if (e instanceof RegraDeNegocioException || e instanceof RecursoNaoEncontradoException
                || e instanceof AccessDeniedException) {
            log.warn("Item {} recusado: {}", localId, e.getMessage());
            return e.getMessage();
        }
        log.error("Erro inesperado no item {}", localId, e);
        return e instanceof DataIntegrityViolationException integridade
                ? ErrorHandler.mensagemDeIntegridade(integridade)
                : "Erro interno ao processar o item";
    }
}
