package com.defulo.api.infrastructure.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.defulo.api.ApiTestBase;
import com.defulo.api.features.inspecao.repository.InspecaoRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SyncTests extends ApiTestBase {

    @Autowired
    private InspecaoRepository inspecoes;

    @Test
    void itemInvalidoNaoDerrubaOLote() throws Exception {
        var dono = produtor();

        var itens = push(dono,
                item("FAZENDA", "CREATE", uuid(), Map.of("nome", "Sem area", "produtorId", dono.getId())),
                item("FAZENDA", "CREATE", uuid(), Map.of("nome", "Boa", "areaTotal", 10.5, "cultura", "Milho",
                        "produtorId", dono.getId())));

        assertThat(itens.get(0).get("status").asString()).isEqualTo("ERROR");
        assertThat(itens.get(1).get("status").asString()).isEqualTo("SUCCESS");
        assertThat(fazendas.findByProdutorId(dono.getId())).hasSize(1);
    }

    @Test
    void fazendaPodeSerCriadaSemCultura() throws Exception {
        var dono = produtor();
        var dados = Map.of("nome", "Sem cultura", "areaTotal", 10, "produtorId", dono.getId());

        assertThat(push(dono, item("FAZENDA", "CREATE", uuid(), dados)).get(0).get("status").asString())
                .isEqualTo("SUCCESS");
        chamar(POST, "/api/fazendas", dono, Map.of("nome", "Outra", "areaTotal", 10, "produtorId", dono.getId()))
                .andExpect(status().isCreated());
    }

    @Test
    void reenvioDeCreateNaoDuplicaMasUpdateComMesmoLocalIdEAplicado() throws Exception {
        var dono = produtor();
        String localId = uuid();
        var criar = item("FAZENDA", "CREATE", localId,
                Map.of("nome", "Original", "areaTotal", 10, "cultura", "Soja", "produtorId", dono.getId()));
        long id = push(dono, criar).get(0).get("remoteId").asLong();

        assertThat(push(dono, criar).get(0).get("remoteId").asLong()).isEqualTo(id);
        push(dono, item("FAZENDA", "UPDATE", localId, Map.of("id", id, "nome", "Editada")));

        assertThat(fazendas.findByProdutorId(dono.getId())).singleElement()
                .satisfies(f -> assertThat(f.getNome()).isEqualTo("Editada"));
    }

    @Test
    void inspecaoGuardaPragasEDataDoAparelho() throws Exception {
        var talhao = talhao(fazenda(produtor()));
        String localId = uuid();

        var resultado = push(engenheiro(), item("INSPECAO_FITOSSANITARIA", "CREATE", localId, Map.of(
                "talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId(),
                "estagioFenologico", "ENCHIMENTOGRAOS", "nivelInfestacao", "ALTO",
                "pragas", List.of("Ferrugem"), "createdAt", "2026-03-10T12:00:00.123Z"))).get(0);

        assertThat(resultado.get("status").asString()).as(resultado.toString()).isEqualTo("SUCCESS");
        var laudo = inspecoes.findByLocalId(localId).orElseThrow();
        assertThat(laudo.getPragas()).contains("Ferrugem");
        assertThat(laudo.getDataInspecao().atZone(ZoneId.systemDefault()).toInstant())
                .isEqualTo(Instant.parse("2026-03-10T12:00:00.123Z"));
        assertThat(laudo.getEstagioFenologico().name()).isEqualTo("ENCHIMENTO_GRAOS");

        var recebido = corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", engenheiro())).get("items").valueStream()
                .filter(i -> i.get("data").path("localId").asString("").equals(localId)).findFirst().orElseThrow();
        assertThat(recebido.get("data").get("pragas").asString()).isEqualTo("[\"Ferrugem\"]");
    }

    @Test
    void loteDeInspecoesAceitaDataComMilissegundosEIsolaErros() throws Exception {
        var talhao = talhao(fazenda(produtor()));
        var outra = fazenda(produtor());
        Map<String, Object> bom = new HashMap<>(Map.of("localId", uuid(), "deviceId", "x",
                "talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId(),
                "estagioFenologico", "VEGETATIVO", "nivelInfestacao", "BAIXO",
                "createdAt", "2026-03-10T12:00:00.123Z"));
        Map<String, Object> fazendaErrada = new HashMap<>(bom);
        fazendaErrada.put("localId", uuid());
        fazendaErrada.put("fazendaId", outra.getId());

        chamar(POST, "/api/sync/inspecoes", engenheiro(), List.of(fazendaErrada, bom))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ERROR"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"));
    }

    @Test
    void pullAvisaExclusoes() throws Exception {
        var dono = produtor();
        var fazenda = fazenda(dono);
        String antes = Instant.now().minusSeconds(5).toString();

        chamar(DELETE, "/api/fazendas/" + fazenda.getId(), dono, null).andExpect(status().isNoContent());

        var item = corpo(get("/api/sync/pull?since=" + antes, dono)).get("items").get(0);
        assertThat(item.get("operation").asString()).isEqualTo("DELETE");
        assertThat(item.get("entityType").asString()).isEqualTo("FAZENDA");
        assertThat(item.get("data").get("id").asLong()).isEqualTo(fazenda.getId());
        assertThat(corpo(get("/api/sync/pull?since=" + antes, produtor())).get("items")).isEmpty();
    }

    @Test
    void rtvRecebeSoOTalhaoVinculadoMesmoQueSejaAntigo() throws Exception {
        var talhao = talhao(fazenda(produtor()));
        talhao(fazenda(produtor()));
        var rtv = rtv();
        String agora = Instant.now().toString();
        assertThat(corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", rtv)).get("items")).isEmpty();

        rtv.setTalhaoId(talhao.getId());
        usuarios.save(rtv);

        assertThat(corpo(get("/api/sync/pull?since=" + agora, rtv)).get("items").valueStream()
                .map(i -> i.get("entityType").asString() + i.get("remoteId").asLong()))
                .containsExactly("TALHAO" + talhao.getId());
        assertThat(corpo(get("/api/sync/pull?since=" + agora, rtv)).get("items").get(0).get("data")
                .get("fazendaNome").asString()).isEqualTo("Original");
    }

    @Test
    void eventoOfflineGuardaADataEmQueAconteceuEPodeSerEditadoEExcluido() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        long id = push(dono, item("EVENTO", "CREATE", uuid(), Map.of("talhaoId", talhao.getId(),
                "nome", "IRRIGACAO", "tipo", "IRRIGACAO", "descricao", "", "data", "2026-03-10T09:00:00-03:00")))
                .get(0).get("remoteId").asLong();

        var evento = corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", dono)).get("items").valueStream()
                .filter(i -> i.get("entityType").asString().equals("EVENTO")).findFirst().orElseThrow();
        assertThat(evento.get("data").get("data").asString()).isEqualTo("2026-03-10T12:00:00Z");

        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", id, "nome", "Irrigação noturna", "descricao", "")));
        get("/api/eventos/" + id, dono).andExpect(jsonPath("$.nome").value("Irrigação noturna"));

        var excluir = item("EVENTO", "DELETE", uuid(), Map.of("id", id));
        assertThat(push(dono, excluir, excluir).valueStream().map(i -> i.get("status").asString()))
                .containsExactly("SUCCESS", "SUCCESS");
        get("/api/eventos/" + id, dono).andExpect(status().isNotFound());
    }

    @Test
    void eventoLevaResponsavelQuantidadeEStatusParaOutroAparelho() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        long id = push(dono, item("EVENTO", "CREATE", uuid(), Map.of("talhaoId", talhao.getId(),
                "nome", "PLANTIO", "tipo", "PLANTIO", "responsavel", "Ana", "quantidadeInformada", "2 sacos/ha",
                "status", "PENDENTE"))).get(0).get("remoteId").asLong();

        assertThat(eventoNoPull(dono).get("status").asString()).isEqualTo("PENDENTE");
        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", id, "status", "EXECUTADO")));

        var dados = eventoNoPull(dono);
        assertThat(dados.get("status").asString()).isEqualTo("EXECUTADO");
        assertThat(dados.get("responsavel").asString()).isEqualTo("Ana");
        assertThat(dados.get("quantidadeInformada").asString()).isEqualTo("2 sacos/ha");
        get("/api/eventos/" + id, dono).andExpect(jsonPath("$.status").value("EXECUTADO"));
    }

    @Test
    void edicaoDoEventoMudaTipoEDataEApagaOsOpcionais() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        long id = push(dono, item("EVENTO", "CREATE", uuid(), Map.of("talhaoId", talhao.getId(),
                "nome", "PLANTIO", "tipo", "PLANTIO", "responsavel", "Ana", "quantidadeInformada", "2 sacos/ha")))
                .get(0).get("remoteId").asLong();

        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", id, "tipo", "COLHEITA",
                "data", "2026-03-10T12:00:00Z", "responsavel", "", "quantidadeInformada", "")));
        // Uma edição sem esses campos não mexe neles.
        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", id, "status", "EXECUTADO")));

        var dados = eventoNoPull(dono);
        assertThat(dados.get("tipo").asString()).isEqualTo("COLHEITA");
        assertThat(dados.get("data").asString()).isEqualTo("2026-03-10T12:00:00Z");
        assertThat(dados.get("responsavel").asString()).isEmpty();
        assertThat(dados.get("quantidadeInformada").asString()).isEmpty();
    }

    @Test
    void eventoSemOsCamposNovosContinuaAceito() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));

        chamar(POST, "/api/eventos", dono, Map.of("talhaoId", talhao.getId(), "nome", "Plantio",
                "descricao", "Linha norte", "tipo", "PLANTIO")).andExpect(status().isCreated());

        assertThat(eventoNoPull(dono).get("status").isNull()).isTrue();
    }

    @Test
    void laudoLevaFotoLocalizacaoEResponsavelParaOutroAparelho() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        var engenheiro = engenheiro();
        var foto = java.util.Base64.getEncoder().encodeToString(
                new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3, 4});
        push(engenheiro, item("INSPECAO_FITOSSANITARIA", "CREATE", uuid(), Map.of(
                "talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId(),
                "latitude", "-11.3", "longitude", "-41.85", "fotoBase64", foto)));

        var laudo = laudoNoPull(dono, "1970-01-01T00:00:00Z");
        assertThat(laudo.get("latitude").asString()).isEqualTo("-11.3");
        assertThat(laudo.get("responsavelNome").asString()).isEqualTo("Pessoa de Teste");
        assertThat(laudo.get("responsavelCrea").isNull()).isTrue();
        get(laudo.get("fotoUrl").asString(), dono).andExpect(status().isOk());

        // Informar o CREA depois faz o laudo voltar no próximo pull.
        Thread.sleep(20);
        String depois = java.time.Instant.now().toString();
        chamar(PUT, "/api/usuarios/" + engenheiro.getId(), engenheiro, Map.of("crea", " BA-12345 "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.crea").value("BA-12345"));
        assertThat(laudoNoPull(dono, depois).get("responsavelCrea").asString()).isEqualTo("BA-12345");
        chamar(PUT, "/api/usuarios/" + dono.getId(), dono, Map.of("crea", "BA-1")).andExpect(status().isBadRequest());
    }

    @Test
    void laudoLevaAAmostragemERecusaAIncompleta() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        var engenheiro = engenheiro();
        var amostragem = Map.of("praga", "Trips", "unidade", "insetos por folha",
                "contagens", List.of(0, 2.5, 4), "nivelDeControle", 2);
        Map<String, Object> laudo = Map.of("talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId());

        var completo = new java.util.HashMap<>(laudo);
        completo.put("amostragens", List.of(amostragem));
        push(engenheiro, item("INSPECAO_FITOSSANITARIA", "CREATE", uuid(), completo));
        var recebida = laudoNoPull(dono, "1970-01-01T00:00:00Z").get("amostragens").get(0);
        assertThat(recebida.get("contagens")).hasSize(3);
        assertThat(recebida.get("nivelDeControle").asDouble()).isEqualTo(2);
        get("/api/inspecoes/por-talhao/" + talhao.getId(), engenheiro)
                .andExpect(jsonPath("$.content[0].amostragens[0].praga").value("Trips"));

        completo.put("amostragens", List.of(Map.of("praga", "Trips", "unidade", "insetos", "contagens", List.of(1))));
        var recusado = push(engenheiro, item("INSPECAO_FITOSSANITARIA", "CREATE", uuid(), completo)).get(0);
        assertThat(recusado.get("errorMessage").asString()).isEqualTo("Informe o nível de controle.");
    }

    private tools.jackson.databind.JsonNode laudoNoPull(com.defulo.api.features.usuario.model.Usuario quem,
            String desde) throws Exception {
        return corpo(get("/api/sync/pull?since=" + desde, quem)).get("items").valueStream()
                .filter(i -> i.get("entityType").asString().equals("INSPECAO_FITOSSANITARIA"))
                .findFirst().orElseThrow().get("data");
    }

    @Test
    void aplicacaoLevaProdutosECarenciaParaOutroAparelho() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        var aplicacao = Map.of("alvo", "Ferrugem", "areaHa", 4.5, "volumeCalda", 150, "produtos", List.of(
                Map.of("nome", "Fungicida A", "dose", 0.5, "unidade", "L/ha", "carenciaDias", 30),
                Map.of("nome", "Óleo B", "dose", 1, "unidade", "L/ha", "carenciaDias", 0)));
        long id = push(dono, item("EVENTO", "CREATE", uuid(), Map.of("talhaoId", talhao.getId(),
                "nome", "Pulverização", "tipo", "APLICACAO", "aplicacao", aplicacao))).get(0).get("remoteId").asLong();

        // Uma atualização parcial não apaga os produtos.
        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", id, "status", "EXECUTADO")));
        var recebida = eventoNoPull(dono).get("aplicacao");
        assertThat(recebida.get("alvo").asString()).isEqualTo("Ferrugem");
        assertThat(recebida.get("produtos")).hasSize(2);
        assertThat(recebida.get("produtos").get(0).get("carenciaDias").asInt()).isEqualTo(30);
        get("/api/eventos/" + id, dono).andExpect(jsonPath("$.aplicacao.produtos[1].nome").value("Óleo B"));

        push(dono, item("EVENTO", "UPDATE", uuid(), Map.of("id", id, "tipo", "CAPINA")));
        assertThat(eventoNoPull(dono).get("aplicacao").isNull()).isTrue();
    }

    @Test
    void aplicacaoComProdutoIncompletoERecusada() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));
        var resultado = push(dono, item("EVENTO", "CREATE", uuid(), Map.of("talhaoId", talhao.getId(),
                "nome", "Pulverização", "tipo", "APLICACAO",
                "aplicacao", Map.of("produtos", List.of(Map.of("nome", "Fungicida A", "dose", 1, "unidade", "L/ha")))))).get(0);
        assertThat(resultado.get("status").asString()).isEqualTo("ERROR");
        assertThat(resultado.get("errorMessage").asString()).isEqualTo("Informe a carência do produto.");
    }

    private tools.jackson.databind.JsonNode eventoNoPull(com.defulo.api.features.usuario.model.Usuario quem)
            throws Exception {
        return corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", quem)).get("items").valueStream()
                .filter(i -> i.get("entityType").asString().equals("EVENTO")).findFirst().orElseThrow().get("data");
    }

    @Test
    void talhaoCriadoOfflineUsaOIdLocalDaFazenda() throws Exception {
        var dono = produtor();
        String fazendaLocal = uuid();

        var itens = push(dono,
                item("FAZENDA", "CREATE", fazendaLocal,
                        Map.of("nome", "Nova", "areaTotal", 10, "produtorId", dono.getId())),
                item("TALHAO", "CREATE", uuid(),
                        Map.of("numero", "01", "area", 5, "cultura", "Soja", "fazendaLocalId", fazendaLocal)),
                item("TALHAO", "CREATE", uuid(),
                        Map.of("numero", "02", "area", 5, "cultura", "Soja", "fazendaLocalId", uuid())),
                item("TRATOR", "CREATE", uuid(), Map.of("nome", "x")));

        assertThat(itens.valueStream().map(i -> i.get("status").asString()))
                .containsExactly("SUCCESS", "SUCCESS", "ERROR", "ERROR");
        assertThat(talhoes.findByFazendaId(itens.get(0).get("remoteId").asLong())).hasSize(1);
    }

    @Test
    void soOResponsavelAlteraOuExcluiOLaudo() throws Exception {
        var talhao = talhao(fazenda(produtor()));
        var responsavel = engenheiro();
        long id = push(responsavel, item("INSPECAO", "CREATE", uuid(),
                Map.of("talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId())))
                .get(0).get("remoteId").asLong();
        var editar = item("INSPECAO", "UPDATE", uuid(), Map.of("id", id, "recomendacaoManejo", "Aplicar"));
        var excluir = item("INSPECAO", "DELETE", uuid(), Map.of("id", id));

        assertThat(push(engenheiro(), editar, excluir).valueStream().map(i -> i.get("status").asString()))
                .containsOnly("ERROR");
        assertThat(push(responsavel, editar, excluir).valueStream().map(i -> i.get("status").asString()))
                .containsOnly("SUCCESS");
        assertThat(inspecoes.existsById(id)).isFalse();
    }

    @Test
    void pullRespeitaOFusoInformado() throws Exception {
        var dono = produtor();
        fazenda(dono);

        for (int horas : new int[] {-10, 0, 10}) {
            var fuso = ZoneOffset.ofHours(horas);
            String passado = OffsetDateTime.now(fuso).minusMinutes(5).toString().replace("+", "%2B");
            String futuro = OffsetDateTime.now(fuso).plusMinutes(5).toString().replace("+", "%2B");
            assertThat(corpo(buscar(passado, dono)).get("items")).as("fuso " + fuso).hasSize(1);
            assertThat(corpo(buscar(futuro, dono)).get("items")).as("fuso " + fuso).isEmpty();
        }
    }

    private org.springframework.test.web.servlet.ResultActions buscar(String desde,
            com.defulo.api.features.usuario.model.Usuario quem) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get(java.net.URI.create("/api/sync/pull?since=" + desde))
                .header("Authorization", "Bearer " + tokens.gerarToken(quem)));
    }

    @Test
    void pullTrazONomeDoProdutorDaFazenda() throws Exception {
        var dono = produtor();
        push(dono, item("FAZENDA", "CREATE", uuid(), Map.of("nome", "Boa", "areaTotal", 10, "produtorId", dono.getId())));

        assertThat(corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", dono)).get("items").get(0).get("data")
                .get("produtorNome").asString()).isEqualTo(dono.getNome());
    }

    @Test
    void capinaEAceitaEChegaAosOutrosAparelhos() throws Exception {
        var dono = produtor();
        var talhao = talhao(fazenda(dono));

        var resultado = push(dono, item("EVENTO", "CREATE", uuid(),
                Map.of("talhaoId", talhao.getId(), "nome", "CAPINA", "tipo", "CAPINA"))).get(0);

        assertThat(resultado.get("status").asString()).as(resultado.toString()).isEqualTo("SUCCESS");
        assertThat(eventoNoPull(dono).get("tipo").asString()).isEqualTo("CAPINA");
    }

    @Test
    void localizacaoDaFazendaEGuardadaEPodeSerApagada() throws Exception {
        var dono = produtor();
        long id = push(dono, item("FAZENDA", "CREATE", uuid(), Map.of("nome", "Boa", "areaTotal", 10,
                "localizacao", "Estrada 1", "produtorId", dono.getId()))).get(0).get("remoteId").asLong();
        assertThat(localizacaoNoPull(dono)).isEqualTo("Estrada 1");

        push(dono, item("FAZENDA", "UPDATE", uuid(), Map.of("id", id, "nome", "Boa 2")));
        get("/api/fazendas/" + id, dono).andExpect(jsonPath("$.localizacao").value("Estrada 1"));

        push(dono, item("FAZENDA", "UPDATE", uuid(), Map.of("id", id, "localizacao", "")));
        assertThat(localizacaoNoPull(dono)).isEmpty();
    }

    private String localizacaoNoPull(com.defulo.api.features.usuario.model.Usuario quem) throws Exception {
        return corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", quem)).get("items").get(0).get("data")
                .get("localizacao").asString();
    }
}
