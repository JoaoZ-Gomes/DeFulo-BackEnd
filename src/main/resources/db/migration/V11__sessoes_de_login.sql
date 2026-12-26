-- V11: sessões do app. Permitem renovar o token de acesso (2 horas) sem pedir a senha.
-- Só o hash do código de renovação é guardado.
CREATE TABLE sessoes (
    id          BIGSERIAL PRIMARY KEY,
    usuario_id  BIGINT      NOT NULL,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    criada_em   TIMESTAMP   NOT NULL,
    expira_em   TIMESTAMP   NOT NULL,

    CONSTRAINT fk_sessao_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE CASCADE
);
CREATE INDEX idx_sessao_usuario ON sessoes(usuario_id);
