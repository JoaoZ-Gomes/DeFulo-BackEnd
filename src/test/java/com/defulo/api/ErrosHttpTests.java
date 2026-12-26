package com.defulo.api;

import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.cors.origens-permitidas=https://app.exemplo.com")
class ErrosHttpTests extends ApiTestBase {

    @Test
    void semTokenRecebe401ComCorpo() throws Exception {
        get("/api/fazendas", null).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401)).andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void requisicaoInvalidaRecebe400ComCorpo() throws Exception {
        var usuario = produtor();
        chamar(POST, "/api/fazendas", usuario, "{quebrado").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
        get("/api/fazendas/abc", usuario).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
        get("/api/fazendas?sort=naoExiste", usuario).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
        get("/api/sync/pull?since=ontem", usuario).andExpect(status().isBadRequest());
        chamar(POST, "/api/sync/push", usuario, Map.of("deviceId", "x")).andExpect(status().isBadRequest());
    }

    @Test
    void rotaInexistenteRecebe404ComCorpo() throws Exception {
        get("/api/nao-existe", produtor()).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void healthNaoExigeLogin() throws Exception {
        get("/api/health", null).andExpect(status().isOk());
        get("/actuator/health", null).andExpect(status().isOk());
    }

    @Test
    void corsAceitaSoOrigemConfigurada() throws Exception {
        mvc.perform(options("/api/sync/inspecoes").header("Origin", "https://app.exemplo.com")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "X-Device-ID"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://app.exemplo.com"));
        mvc.perform(options("/api/fazendas").header("Origin", "https://outro.exemplo.com")
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isForbidden());
    }
}
