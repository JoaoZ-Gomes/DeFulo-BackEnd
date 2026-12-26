package com.defulo.api.infrastructure.sync;

import static org.assertj.core.api.Assertions.assertThat;

import com.defulo.api.ApiTestBase;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.features.usuario.model.Usuario;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class SafraTests extends ApiTestBase {

    @Test
    void eventoELaudoEntramNaSafraAbertaELevamOCusto() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        criarEvento(dono, talhao, Map.of("custo", 10));

        long safra = sucesso(dono, "CREATE", dados(talhao, Map.of("cultura", "Milho", "cultivar", "AG 8088")));
        criarEvento(dono, talhao, Map.of("custo", 1500.5));
        push(engenheiro(), item("INSPECAO_FITOSSANITARIA", "CREATE", uuid(),
                Map.of("talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId())));

        assertThat(noPull(dono, "SAFRA").get(0).get("cultivar").asString()).isEqualTo("AG 8088");
        assertThat(noPull(dono, "SAFRA").get(0).get("dataPlantio").asString()).isEqualTo("2026-10-20");
        assertThat(noPull(dono, "TALHAO").get(0).get("cultura").asString()).isEqualTo("Milho");
        var eventos = noPull(dono, "EVENTO");
        assertThat(eventos.stream().filter(e -> e.get("safraId").isNull())).singleElement()
                .satisfies(e -> assertThat(e.get("custo").asDouble()).isEqualTo(10));
        assertThat(eventos.stream().filter(e -> !e.get("safraId").isNull())).singleElement().satisfies(e -> {
            assertThat(e.get("safraId").asLong()).isEqualTo(safra);
            assertThat(e.get("custo").asDouble()).isEqualTo(1500.5);
        });
        assertThat(noPull(dono, "INSPECAO_FITOSSANITARIA").get(0).get("safraId").asLong()).isEqualTo(safra);
    }

    @Test
    void soUmaSafraAbertaPorTalhao() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        long primeira = sucesso(dono, "CREATE", dados(talhao, Map.of()));
        assertThat(erro(dono, "CREATE", dados(talhao, Map.of()))).contains("já tem uma safra aberta");

        var encerrar = Map.of("id", primeira, "encerradaEm", "2027-02-20", "producaoKg", 18000);
        assertThat(sucesso(dono, "UPDATE", dados(talhao, encerrar))).isEqualTo(primeira);
        sucesso(dono, "CREATE", dados(talhao, Map.of("cultura", "Milho")));

        // Reabrir a primeira deixaria duas abertas.
        assertThat(erro(dono, "UPDATE", dados(talhao, Map.of("id", primeira)))).contains("já tem uma safra aberta");
        assertThat(noPull(dono, "SAFRA").stream().filter(s -> s.get("id").asLong() == primeira)).singleElement()
                .satisfies(s -> assertThat(s.get("producaoKg").asDouble()).isEqualTo(18000));
    }

    @Test
    void encerramentoExigeProducaoEDataDepoisDoPlantio() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        long safra = sucesso(dono, "CREATE", dados(talhao, Map.of()));

        assertThat(erro(dono, "UPDATE", dados(talhao, Map.of("id", safra, "encerradaEm", "2027-02-20"))))
                .contains("total colhido");
        assertThat(erro(dono, "UPDATE",
                dados(talhao, Map.of("id", safra, "encerradaEm", "2026-01-01", "producaoKg", 1))))
                .contains("antes do plantio");

        // Lavoura perdida também encerra, e a safra pode ser reaberta.
        sucesso(dono, "UPDATE", dados(talhao, Map.of("id", safra, "encerradaEm", "2027-02-20", "producaoKg", 0)));
        sucesso(dono, "UPDATE", dados(talhao, Map.of("id", safra)));
        assertThat(noPull(dono, "SAFRA").get(0).get("encerradaEm").isNull()).isTrue();
        assertThat(noPull(dono, "SAFRA").get(0).get("producaoKg").isNull()).isTrue();
    }

    @Test
    void excluirASafraMantemOsEventos() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        long safra = sucesso(dono, "CREATE", dados(talhao, Map.of()));
        criarEvento(dono, talhao, Map.of());

        push(dono, item("SAFRA", "DELETE", uuid(), Map.of("id", safra)));

        assertThat(noPull(dono, "EVENTO")).singleElement()
                .satisfies(e -> assertThat(e.get("safraId").isNull()).isTrue());
        assertThat(noPull(dono, "SAFRA")).singleElement()
                .satisfies(s -> assertThat(s.get("id").asLong()).isEqualTo(safra));
        // Outro aparelho ainda não sabia da exclusão: o registro não se perde.
        criarEvento(dono, talhao, Map.of("safraId", safra));
    }

    @Test
    void safraEDeQuemTemAcessoAoTalhao() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        long safra = sucesso(dono, "CREATE", dados(talhao, Map.of()));
        var outro = produtor();

        assertThat(erro(outro, "UPDATE", dados(talhao, Map.of("id", safra)))).contains("permissão");
        assertThat(erro(outro, "DELETE", Map.of("id", safra))).contains("permissão");
        assertThat(noPull(outro, "SAFRA")).isEmpty();
        var rtv = rtv();
        rtv.setTalhaoId(talhao.getId());
        usuarios.save(rtv);
        assertThat(noPull(rtv, "SAFRA")).hasSize(1);

        var evento = evento(talhao(fazenda(outro)), Map.of("safraId", safra));
        assertThat(push(outro, item("EVENTO", "CREATE", uuid(), evento)).get(0).get("errorMessage").asString())
                .contains("não é deste talhão");
        assertThat(erro("TALHAO", dono, "DELETE", Map.of("id", talhao.getId()))).contains("possui safras");
    }

    @Test
    void custoPodeSerApagadoESoMudaSeForInformado() throws Exception {
        var dono = produtor();
        long evento = criarEvento(dono, talhao(fazenda(dono)), Map.of("custo", 99.9));

        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", evento, "status", "EXECUTADO")));
        assertThat(noPull(dono, "EVENTO").get(0).get("custo").asDouble()).isEqualTo(99.9);
        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", evento, "custo", 0)));
        assertThat(noPull(dono, "EVENTO").get(0).get("custo").isNull()).isTrue();
    }

    private static Map<String, Object> dados(Talhao talhao, Map<String, ?> outros) {
        Map<String, Object> dados = new HashMap<>(Map.of("talhaoId", talhao.getId(), "cultura", "Soja",
                "dataPlantio", "2026-10-20", "areaHa", 5));
        dados.putAll(outros);
        return dados;
    }

    private static Map<String, Object> evento(Talhao talhao, Map<String, ?> outros) {
        Map<String, Object> dados = new HashMap<>(Map.of("talhaoId", talhao.getId(), "nome", "CAPINA",
                "tipo", "CAPINA", "descricao", "Capina manual"));
        dados.putAll(outros);
        return dados;
    }

    private long criarEvento(Usuario quem, Talhao talhao, Map<String, ?> outros) throws Exception {
        var resposta = push(quem, item("EVENTO", "CREATE", uuid(), evento(talhao, outros))).get(0);
        assertThat(resposta.get("status").asString()).as(resposta.toString()).isEqualTo("SUCCESS");
        return resposta.get("remoteId").asLong();
    }

    private long sucesso(Usuario quem, String operacao, Map<String, ?> dados) throws Exception {
        var resposta = push(quem, item("SAFRA", operacao, uuid(), dados)).get(0);
        assertThat(resposta.get("status").asString()).as(resposta.toString()).isEqualTo("SUCCESS");
        return resposta.get("remoteId").asLong();
    }

    private String erro(Usuario quem, String operacao, Map<String, ?> dados) throws Exception {
        return erro("SAFRA", quem, operacao, dados);
    }

    private String erro(String tipo, Usuario quem, String operacao, Map<String, ?> dados) throws Exception {
        var resposta = push(quem, item(tipo, operacao, uuid(), dados)).get(0);
        assertThat(resposta.get("status").asString()).as(resposta.toString()).isEqualTo("ERROR");
        return resposta.get("errorMessage").asString();
    }

    private List<JsonNode> noPull(Usuario quem, String tipo) throws Exception {
        return corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", quem)).get("items").valueStream()
                .filter(i -> i.get("entityType").asString().equals(tipo)).map(i -> i.get("data")).toList();
    }
}
