package com.defulo.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.defulo.api.features.usuario.model.Usuario;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

class SessaoTests extends ApiTestBase {

    @Autowired
    private PasswordEncoder encoder;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void renovaSemSenhaEEstendeAValidade() throws Exception {
        Usuario pessoa = comSenha();
        String codigo = entrar(pessoa);
        jdbc.update("UPDATE sessoes SET expira_em = now() + interval '1 day' WHERE usuario_id = ?", pessoa.getId());

        String token = corpo(renovar(codigo).andExpect(status().isOk())).get("token").asString();

        assertThat(tokens.getSubject(token)).isEqualTo(pessoa.getEmail());
        assertThat(jdbc.queryForObject("SELECT expira_em > now() + interval '28 days' FROM sessoes WHERE usuario_id = ?",
                Boolean.class, pessoa.getId())).isTrue();
        renovar(codigo).andExpect(status().isOk());
    }

    @Test
    void naoGuardaOCodigoNoBanco() throws Exception {
        Usuario pessoa = comSenha();
        String codigo = entrar(pessoa);

        assertThat(jdbc.queryForObject("SELECT token_hash FROM sessoes WHERE usuario_id = ?",
                String.class, pessoa.getId())).hasSize(64).isNotEqualTo(codigo);
    }

    @Test
    void recusaSessaoExpiradaEncerradaOuInventada() throws Exception {
        Usuario pessoa = comSenha();
        String expirada = entrar(pessoa);
        jdbc.update("UPDATE sessoes SET expira_em = now() - interval '1 day' WHERE usuario_id = ?", pessoa.getId());
        renovar(expirada).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.mensagem").isNotEmpty());

        String encerrada = entrar(pessoa);
        String outroAparelho = entrar(pessoa);
        chamar(POST, "/api/auth/logout", null, Map.of("refreshToken", encerrada)).andExpect(status().isNoContent());
        renovar(encerrada).andExpect(status().isUnauthorized());
        renovar(outroAparelho).andExpect(status().isOk());

        renovar("inventado").andExpect(status().isUnauthorized());
        chamar(POST, "/api/auth/refresh", null, Map.of()).andExpect(status().isUnauthorized());
    }

    @Test
    void excluirOUsuarioEncerraASessao() throws Exception {
        Usuario pessoa = comSenha();
        String codigo = entrar(pessoa);

        usuarios.delete(pessoa);

        renovar(codigo).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenDeAcessoValidoAindaPodeSerTrocado() throws Exception {
        chamar(POST, "/api/auth/refresh", null, Map.of("token", tokens.gerarToken(comSenha())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void trocarASenhaDesconectaOsOutrosAparelhos() throws Exception {
        Usuario pessoa = comSenha();
        String este = entrar(pessoa);
        String outro = entrar(pessoa);
        String tokenAntigo = tokenDeAcessoEmitidoAntes(pessoa);

        trocar(pessoa, "segredo-123", "senha-nova", este).andExpect(status().isNoContent());

        renovar(outro).andExpect(status().isUnauthorized());
        chamar(POST, "/api/auth/refresh", null, Map.of("token", tokenAntigo)).andExpect(status().isUnauthorized());
        String novo = corpo(renovar(este).andExpect(status().isOk())).get("token").asString();
        chamar(POST, "/api/auth/refresh", null, Map.of("token", novo)).andExpect(status().isOk());
        login(pessoa, "segredo-123").andExpect(status().isUnauthorized());
        login(pessoa, "senha-nova").andExpect(status().isOk());
    }

    @Test
    void trocarASenhaExigeAAtualELimitaTentativas() throws Exception {
        Usuario pessoa = comSenha();
        String codigo = entrar(pessoa);

        chamar(PUT, "/api/auth/senha", null, Map.of("senhaAtual", "segredo-123", "novaSenha", "senha-nova"))
                .andExpect(status().isUnauthorized());
        trocar(pessoa, "segredo-123", "curta", codigo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.novaSenha").isNotEmpty());
        for (int i = 0; i < 5; i++) {
            trocar(pessoa, "errada", "senha-nova", codigo).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value("A senha atual está incorreta."));
        }
        trocar(pessoa, "segredo-123", "senha-nova", codigo).andExpect(status().isTooManyRequests());
        renovar(codigo).andExpect(status().isOk());
    }

    private ResultActions trocar(Usuario pessoa, String atual, String nova, String codigo) throws Exception {
        return chamar(PUT, "/api/auth/senha", pessoa,
                Map.of("senhaAtual", atual, "novaSenha", nova, "refreshToken", codigo));
    }

    private ResultActions login(Usuario pessoa, String senha) throws Exception {
        return chamar(POST, "/api/auth/login", null, Map.of("email", pessoa.getEmail(), "senha", senha));
    }

    /** A emissão tem precisão de segundos: espera virar o segundo para o token ser mesmo anterior. */
    private String tokenDeAcessoEmitidoAntes(Usuario pessoa) throws InterruptedException {
        String token = tokens.gerarToken(pessoa);
        Thread.sleep(1100);
        return token;
    }

    private Usuario comSenha() {
        Usuario pessoa = produtor();
        pessoa.setSenha(encoder.encode("segredo-123"));
        return usuarios.save(pessoa);
    }

    private String entrar(Usuario pessoa) throws Exception {
        return corpo(chamar(POST, "/api/auth/login", null,
                Map.of("email", pessoa.getEmail(), "senha", "segredo-123")).andExpect(status().isOk()))
                .get("refreshToken").asString();
    }

    private ResultActions renovar(String codigo) throws Exception {
        return chamar(POST, "/api/auth/refresh", null, Map.of("refreshToken", codigo));
    }
}
