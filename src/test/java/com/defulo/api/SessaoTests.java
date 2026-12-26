package com.defulo.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.defulo.api.features.usuario.model.Usuario;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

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

    private org.springframework.test.web.servlet.ResultActions renovar(String codigo) throws Exception {
        return chamar(POST, "/api/auth/refresh", null, Map.of("refreshToken", codigo));
    }
}
