package com.defulo.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.defulo.api.features.usuario.model.Usuario;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SegurancaTests extends ApiTestBase {

    @Test
    void produtorNaoAlteraNemExcluiFazendaAlheiaPeloSync() throws Exception {
        var alvo = fazenda(produtor());
        var invasor = produtor();

        var itens = push(invasor,
                item("FAZENDA", "UPDATE", uuid(), Map.of("id", alvo.getId(), "nome", "Invadida")),
                item("FAZENDA", "DELETE", uuid(), Map.of("id", alvo.getId())));

        assertThat(itens.get(0).get("status").asString()).isEqualTo("ERROR");
        assertThat(itens.get(1).get("status").asString()).isEqualTo("ERROR");
        assertThat(fazendas.findById(alvo.getId()).orElseThrow().getNome()).isEqualTo("Original");
    }

    @Test
    void produtorNaoCriaRegistrosNaFazendaAlheiaPeloSync() throws Exception {
        var alvo = fazenda(produtor());
        var invasor = produtor();

        var itens = push(invasor,
                item("FAZENDA", "CREATE", uuid(), Map.of("nome", "Plantada", "areaTotal", 1, "cultura", "Soja",
                        "produtorId", alvo.getProdutor().getId())),
                item("TALHAO", "CREATE", uuid(), Map.of("numero", "99", "area", 1, "cultura", "Soja",
                        "fazendaId", alvo.getId())));

        assertThat(itens.get(0).get("status").asString()).isEqualTo("ERROR");
        assertThat(itens.get(1).get("status").asString()).isEqualTo("ERROR");
    }

    @Test
    void pullTrazSoOsDadosDeQuemPediu() throws Exception {
        var minha = talhao(fazenda(produtor()));
        var alheia = talhao(fazenda(produtor()));

        var resposta = corpo(get("/api/sync/pull?since=1970-01-01T00:00:00Z", minha.getFazenda().getProdutor()));

        var fazendasRecebidas = resposta.get("items").valueStream()
                .filter(i -> i.get("entityType").asString().equals("FAZENDA"))
                .map(i -> i.get("remoteId").asLong()).toList();
        var talhoesRecebidos = resposta.get("items").valueStream()
                .filter(i -> i.get("entityType").asString().equals("TALHAO"))
                .map(i -> i.get("remoteId").asLong()).toList();
        assertThat(fazendasRecebidas).containsExactly(minha.getFazenda().getId())
                .doesNotContain(alheia.getFazenda().getId());
        assertThat(talhoesRecebidos).containsExactly(minha.getId());
    }

    @Test
    void soAdminOuOProprioMexeEmUsuarios() throws Exception {
        var alvo = produtor();
        var curioso = produtor();

        for (String rota : new String[] {"/api/usuarios", "/api/produtores", "/api/rtvs", "/api/engenheiros"}) {
            get(rota, curioso).andExpect(status().isForbidden());
            get(rota, admin()).andExpect(status().isOk());
        }
        get("/api/usuarios/" + alvo.getId(), curioso).andExpect(status().isForbidden());
        get("/api/produtores/" + alvo.getId(), curioso).andExpect(status().isForbidden());
        chamar(PUT, "/api/produtores/" + alvo.getId(), curioso, Map.of("nome", "Trocado"))
                .andExpect(status().isForbidden());
        chamar(DELETE, "/api/usuarios/" + alvo.getId(), curioso, null).andExpect(status().isForbidden());
        assertThat(usuarios.existsById(alvo.getId())).isTrue();

        get("/api/produtores/" + alvo.getId(), alvo).andExpect(status().isOk());
        chamar(PUT, "/api/produtores/" + alvo.getId(), alvo, Map.of("nome", "Nome Novo"))
                .andExpect(status().isOk());
    }

    @Test
    void adminCriaGestorMasProdutorNao() throws Exception {
        var gestor = Map.of("nome", "Gestora", "email", uuid() + "@teste.local", "senha", "segredo-123",
                "perfil", "GESTOR");

        chamar(POST, "/api/usuarios", produtor(), gestor).andExpect(status().isForbidden());
        chamar(POST, "/api/usuarios", admin(), gestor).andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("GESTOR"));
    }

    @Test
    void engenheiroCadastradoSoEntraDepoisDeAprovado() throws Exception {
        String email = uuid() + "@teste.local";
        var cadastro = Map.of("nome", "Engenheira Nova", "email", email, "senha", "segredo-123");
        var login = Map.of("email", email, "senha", "segredo-123");
        long id = corpo(chamar(POST, "/api/engenheiros", null, cadastro).andExpect(status().isCreated()))
                .get("id").asLong();

        chamar(POST, "/api/auth/login", null, login).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Cadastro aguardando aprovação de um administrador."));
        chamar(PUT, "/api/usuarios/" + id + "/aprovacao", engenheiro(), null).andExpect(status().isForbidden());
        chamar(PUT, "/api/usuarios/" + id + "/aprovacao", admin(), null).andExpect(status().isOk());
        chamar(POST, "/api/auth/login", null, login).andExpect(status().isOk());
    }

    @Test
    void adminVinculaRtvAoTalhao() throws Exception {
        var talhao = talhao(fazenda(produtor()));
        var rtv = rtv();
        get("/api/talhoes/" + talhao.getId(), rtv).andExpect(status().isForbidden());

        // O próprio RTV não pode escolher a que talhão tem acesso.
        chamar(PUT, "/api/usuarios/" + rtv.getId(), rtv, Map.of("talhaoId", talhao.getId()))
                .andExpect(status().isForbidden());
        chamar(PUT, "/api/usuarios/" + rtv.getId(), admin(), Map.of("talhaoId", talhao.getId()))
                .andExpect(status().isOk());

        get("/api/talhoes/" + talhao.getId(), rtv).andExpect(status().isOk());
    }

    @Test
    void listagemDeInspecoesNaoExpoeDadosDoUsuario() throws Exception {
        var talhao = talhao(fazenda(produtor()));
        var engenheiro = engenheiro();
        push(engenheiro, item("INSPECAO", "CREATE", uuid(),
                Map.of("talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId())));

        String corpo = get("/api/inspecoes/por-talhao/" + talhao.getId(), engenheiro)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].talhaoId").value(talhao.getId()))
                .andReturn().getResponse().getContentAsString();

        assertThat(corpo).doesNotContain("senha", "hash-que-nao-pode-vazar", "cpf", engenheiro.getEmail());
    }

    @Test
    void localIdNaoPodeSerUmCaminhoDeArquivo() throws Exception {
        var talhao = talhao(fazenda(produtor()));
        Map<String, Object> laudo = new HashMap<>(Map.of(
                "localId", "../../fora-" + System.nanoTime(), "deviceId", "x",
                "talhaoId", talhao.getId(), "fazendaId", talhao.getFazenda().getId(),
                "estagioFenologico", "VEGETATIVO", "nivelInfestacao", "BAIXO", "fotoBase64", "/9j/4AAQ"));

        chamar(POST, "/api/sync/inspecoes", engenheiro(), java.util.List.of(laudo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tokenDeUsuarioExcluidoRecebe401() throws Exception {
        Usuario usuario = produtor();
        String token = tokens.gerarToken(usuario);
        usuarios.delete(usuario);

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/fazendas")
                .header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }

    @Test
    void bloqueiaLoginDepoisDeCincoErros() throws Exception {
        var login = Map.of("email", uuid() + "@teste.local", "senha", "errada");
        for (int i = 0; i < 5; i++) {
            chamar(POST, "/api/auth/login", null, login).andExpect(status().isUnauthorized());
        }
        chamar(POST, "/api/auth/login", null, login).andExpect(status().isTooManyRequests());
    }
}
