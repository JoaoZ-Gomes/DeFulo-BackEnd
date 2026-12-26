package com.defulo.api.infrastructure.sync.service;

import com.defulo.api.features.evento.model.EventoManejo;
import com.defulo.api.features.evento.repository.EventoRepository;
import com.defulo.api.features.fazenda.model.Fazenda;
import com.defulo.api.features.fazenda.repository.FazendaRepository;
import com.defulo.api.features.inspecao.model.InspecaoCampo;
import com.defulo.api.features.inspecao.repository.InspecaoRepository;
import com.defulo.api.features.safra.model.Safra;
import com.defulo.api.features.safra.repository.SafraRepository;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.infrastructure.security.AuthorizationService;
import com.defulo.api.infrastructure.sync.dto.SyncPullItemDTO;
import com.defulo.api.infrastructure.sync.dto.SyncPullResponseDTO;
import com.defulo.api.infrastructure.sync.model.SyncExclusao;
import com.defulo.api.infrastructure.sync.repository.SyncExclusaoRepository;
import com.defulo.api.infrastructure.tempo.DataHora;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entrega ao app o que mudou desde a última sincronização (pull), só com o que
 * a pessoa pode ver: acesso amplo recebe tudo, produtor recebe as próprias
 * fazendas e RTV recebe o talhão vinculado.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SyncPullService {

    private final FazendaRepository fazendaRepository;
    private final TalhaoRepository talhaoRepository;
    private final SafraRepository safraRepository;
    private final EventoRepository eventoRepository;
    private final InspecaoRepository inspecaoRepository;
    private final SyncExclusaoRepository exclusaoRepository;
    private final AuthorizationService authorizationService;

    public SyncPullResponseDTO performPullSync(String since) {
        LocalDateTime desde = DataHora.ler(since);
        // Lido antes das consultas: o que mudar durante elas vem no próximo pull.
        LocalDateTime agora = LocalDateTime.now();

        SyncPullResponseDTO response = new SyncPullResponseDTO();
        response.setItems(buscar(authorizationService.getUsuarioAutenticado(), desde));
        response.setServerTimestamp(DataHora.emUtc(agora));
        return response;
    }

    private List<SyncPullItemDTO> buscar(Usuario usuario, LocalDateTime desde) {
        if (authorizationService.isAcessoAmplo(usuario)) {
            return juntar(
                    fazendaRepository.findByDataAtualizacaoGreaterThanEqual(desde),
                    talhaoRepository.findByDataAtualizacaoGreaterThanEqual(desde),
                    safraRepository.findByDataAtualizacaoGreaterThanEqual(desde),
                    eventoRepository.findByDataAtualizacaoGreaterThanEqual(desde),
                    inspecaoRepository.findByAtualizadoEmGreaterThanEqual(desde),
                    exclusaoRepository.findByExcluidoEmGreaterThanEqual(desde));
        }
        if (usuario.getPerfil() == Perfil.PRODUTOR) {
            Long id = usuario.getId();
            return juntar(
                    fazendaRepository.findByProdutorIdAndDataAtualizacaoGreaterThanEqual(id, desde),
                    talhaoRepository.findByFazendaProdutorIdAndDataAtualizacaoGreaterThanEqual(id, desde),
                    safraRepository.findByTalhaoFazendaProdutorIdAndDataAtualizacaoGreaterThanEqual(id, desde),
                    eventoRepository.findByTalhaoFazendaProdutorIdAndDataAtualizacaoGreaterThanEqual(id, desde),
                    inspecaoRepository.findByFazendaProdutorIdAndAtualizadoEmGreaterThanEqual(id, desde),
                    exclusaoRepository.findByProdutorIdAndExcluidoEmGreaterThanEqual(id, desde));
        }
        Long talhaoId = usuario.getTalhaoId();
        if (talhaoId == null) {
            return List.of();
        }
        if (!usuario.getDataAtualizacao().isBefore(desde)) {
            // O cadastro mudou desde o último pull: o talhão pode ser outro, então envia o histórico dele.
            desde = LocalDateTime.of(1970, 1, 1, 0, 0);
        }
        return juntar(
                List.of(),
                talhaoRepository.findByIdAndDataAtualizacaoGreaterThanEqual(talhaoId, desde),
                safraRepository.findByTalhaoIdAndDataAtualizacaoGreaterThanEqual(talhaoId, desde),
                eventoRepository.findByTalhaoIdAndDataAtualizacaoGreaterThanEqual(talhaoId, desde),
                inspecaoRepository.findByTalhaoIdAndAtualizadoEmGreaterThanEqual(talhaoId, desde),
                exclusaoRepository.findByTalhaoIdAndExcluidoEmGreaterThanEqual(talhaoId, desde));
    }

    private static List<SyncPullItemDTO> juntar(List<Fazenda> fazendas, List<Talhao> talhoes, List<Safra> safras,
            List<EventoManejo> eventos, List<InspecaoCampo> inspecoes, List<SyncExclusao> exclusoes) {
        List<SyncPullItemDTO> itens = new ArrayList<>();
        fazendas.forEach(f -> itens.add(item(f)));
        talhoes.forEach(t -> itens.add(item(t)));
        // Antes dos eventos e laudos, que apontam para elas.
        safras.forEach(s -> itens.add(item(s)));
        eventos.forEach(e -> itens.add(item(e)));
        inspecoes.forEach(i -> itens.add(item(i)));
        exclusoes.forEach(x -> itens.add(item(x)));
        return itens;
    }

    private static SyncPullItemDTO item(Fazenda f) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", f.getId());
        data.put("nome", f.getNome());
        data.put("areaTotal", f.getAreaTotal());
        data.put("cultura", f.getCultura());
        data.put("localizacao", f.getLocalizacao());
        data.put("produtorId", f.getProdutor().getId());
        data.put("produtorNome", f.getProdutor().getNome());
        data.put("dataCriacao", DataHora.emUtc(f.getDataCriacao()));
        return item(TipoEntidade.FAZENDA, f.getId(), data, f.getDataAtualizacao());
    }

    private static SyncPullItemDTO item(Talhao t) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", t.getId());
        data.put("numero", t.getNumero());
        data.put("area", t.getArea());
        data.put("cultura", t.getCultura());
        data.put("fazendaId", t.getFazenda().getId());
        // O RTV não recebe a fazenda, mas o app precisa do nome para mostrar o talhão.
        data.put("fazendaNome", t.getFazenda().getNome());
        data.put("limiteCriticoUmidade", t.getLimiteCriticoUmidade());
        data.put("dataPlantio", t.getDataPlantio() != null ? t.getDataPlantio().toString() : null);
        data.put("dataCriacao", DataHora.emUtc(t.getDataCriacao()));
        return item(TipoEntidade.TALHAO, t.getId(), data, t.getDataAtualizacao());
    }

    private static SyncPullItemDTO item(Safra s) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", s.getId());
        data.put("talhaoId", s.getTalhao().getId());
        data.put("cultura", s.getCultura());
        data.put("cultivar", s.getCultivar());
        data.put("dataPlantio", s.getDataPlantio().toString());
        data.put("areaHa", s.getAreaHa());
        data.put("encerradaEm", s.getEncerradaEm() != null ? s.getEncerradaEm().toString() : null);
        data.put("producaoKg", s.getProducaoKg());
        data.put("dataCriacao", DataHora.emUtc(s.getDataCriacao()));
        return item(TipoEntidade.SAFRA, s.getId(), data, s.getDataAtualizacao());
    }

    private static SyncPullItemDTO item(EventoManejo e) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", e.getId());
        data.put("nome", e.getNome());
        data.put("descricao", e.getDescricao());
        data.put("tipo", e.getTipo().name());
        data.put("data", DataHora.emUtc(e.getData()));
        data.put("talhaoId", e.getTalhao() != null ? e.getTalhao().getId() : null);
        data.put("rtvId", e.getRtv() != null ? e.getRtv().getId() : null);
        data.put("quantidadeValor", e.getQuantidadeValor());
        data.put("quantidadeUnidade", e.getQuantidadeUnidade());
        data.put("quantidadeInformada", e.getQuantidadeInformada());
        data.put("responsavel", e.getResponsavel());
        data.put("status", e.getStatus() != null ? e.getStatus().name() : null);
        data.put("aplicacao", e.getAplicacao());
        data.put("custo", e.getCusto());
        data.put("safraId", e.getSafra() != null ? e.getSafra().getId() : null);
        return item(TipoEntidade.EVENTO, e.getId(), data, e.getDataAtualizacao());
    }

    private static SyncPullItemDTO item(InspecaoCampo i) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", i.getId());
        data.put("localId", i.getLocalId());
        data.put("fazendaId", i.getFazenda().getId());
        data.put("talhaoId", i.getTalhao().getId());
        data.put("estagioFenologico", i.getEstagioFenologico().name());
        data.put("nivelInfestacao", i.getNivelInfestacao().name());
        // Lista em JSON, como na API REST.
        data.put("pragas", i.getPragas());
        data.put("observacoesTecnicas", i.getObservacoesTecnicas());
        data.put("recomendacaoManejo", i.getRecomendacaoManejo());
        data.put("latitude", i.getLatitude());
        data.put("longitude", i.getLongitude());
        data.put("fotoUrl", i.getFotoUrl());
        data.put("amostragens", i.getAmostragens());
        data.put("safraId", i.getSafra() != null ? i.getSafra().getId() : null);
        data.put("responsavelNome", i.getEngenheiro().getNome());
        data.put("responsavelCrea", i.getEngenheiro().getCrea());
        data.put("dataInspecao", DataHora.emUtc(i.getDataInspecao()));
        return item(TipoEntidade.INSPECAO_FITOSSANITARIA, i.getId(), data, i.getAtualizadoEm());
    }

    private static SyncPullItemDTO item(SyncExclusao x) {
        SyncPullItemDTO item = item(TipoEntidade.valueOf(x.getEntityType()), x.getRemoteId(),
                Map.of("id", x.getRemoteId()), x.getExcluidoEm());
        item.setOperation("DELETE");
        return item;
    }

    private static SyncPullItemDTO item(TipoEntidade tipo, Long id, Map<String, Object> data,
            LocalDateTime atualizadoEm) {
        SyncPullItemDTO item = new SyncPullItemDTO();
        item.setRemoteId(id);
        item.setEntityType(tipo.name());
        item.setOperation("UPDATE");
        item.setData(data);
        item.setUpdatedAt(DataHora.emUtc(atualizadoEm));
        return item;
    }
}
