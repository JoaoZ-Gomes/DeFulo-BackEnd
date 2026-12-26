package com.defulo.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.defulo.api.features.engenheiro.model.Engenheiro;
import com.defulo.api.features.fazenda.model.Fazenda;
import com.defulo.api.features.fazenda.repository.FazendaRepository;
import com.defulo.api.features.produtor.model.Produtor;
import com.defulo.api.features.rtv.model.Rtv;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.security.TokenService;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Base dos testes que chamam a API por HTTP, com banco real e descartável. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@ActiveProfiles("test")
public abstract class ApiTestBase {

    protected static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected UsuarioRepository usuarios;
    @Autowired
    protected FazendaRepository fazendas;
    @Autowired
    protected TalhaoRepository talhoes;
    @Autowired
    protected TokenService tokens;

    protected <T extends Usuario> T salvar(T usuario, Perfil perfil) {
        usuario.setNome("Pessoa de Teste");
        usuario.setEmail(UUID.randomUUID() + "@teste.local");
        usuario.setSenha("hash-que-nao-pode-vazar");
        usuario.setPerfil(perfil);
        return usuarios.save(usuario);
    }

    protected Produtor produtor() {
        return salvar(new Produtor(), Perfil.PRODUTOR);
    }

    protected Engenheiro engenheiro() {
        return salvar(new Engenheiro(), Perfil.ENGENHEIRO);
    }

    protected Rtv rtv() {
        return salvar(new Rtv(), Perfil.RTV);
    }

    protected Usuario admin() {
        return salvar(new Usuario(), Perfil.ADM);
    }

    protected Fazenda fazenda(Produtor dono) {
        Fazenda fazenda = new Fazenda();
        fazenda.setNome("Original");
        fazenda.setAreaTotal(BigDecimal.TEN);
        fazenda.setCultura("Soja");
        fazenda.setProdutor(dono);
        return fazendas.save(fazenda);
    }

    protected Talhao talhao(Fazenda fazenda) {
        Talhao talhao = new Talhao();
        talhao.setNumero("01");
        talhao.setArea(5.0);
        talhao.setCultura("Soja");
        talhao.setFazenda(fazenda);
        return talhoes.save(talhao);
    }

    protected ResultActions chamar(HttpMethod metodo, String rota, Usuario quem, Object corpo) throws Exception {
        var req = request(metodo, rota);
        if (quem != null) {
            req.header("Authorization", "Bearer " + tokens.gerarToken(quem));
        }
        if (corpo != null) {
            req.contentType(MediaType.APPLICATION_JSON)
                    .content(corpo instanceof String s ? s : JSON.writeValueAsString(corpo));
        }
        return mvc.perform(req);
    }

    protected ResultActions get(String rota, Usuario quem) throws Exception {
        return chamar(HttpMethod.GET, rota, quem, null);
    }

    protected JsonNode corpo(ResultActions resposta) throws Exception {
        return JSON.readTree(resposta.andReturn().getResponse().getContentAsString());
    }

    protected static Map<String, Object> item(String tipo, String operacao, String localId, Map<String, ?> payload) {
        Map<String, Object> item = new HashMap<>();
        item.put("localId", localId);
        item.put("entityType", tipo);
        item.put("operation", operacao);
        item.put("payload", payload);
        item.put("checksum", "teste");
        return item;
    }

    protected static String uuid() {
        return UUID.randomUUID().toString();
    }

    /** Envia um lote pelo sync e devolve o resultado de cada item. */
    @SafeVarargs
    protected final JsonNode push(Usuario quem, Map<String, Object>... itens) throws Exception {
        var resposta = chamar(HttpMethod.POST, "/api/sync/push", quem,
                Map.of("deviceId", "aparelho-" + quem.getId(), "items", List.of(itens)));
        return corpo(resposta.andExpect(
                org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())).get("items");
    }
}
