-- V10: aprovação de cadastro, cultura opcional, exclusões no pull e ajuste de índices.

-- Engenheiro e RTV se cadastram sozinhos, mas só entram depois de aprovados.
-- Quem já existe continua com acesso.
ALTER TABLE usuarios
    ADD COLUMN status_cadastro VARCHAR(20) NOT NULL DEFAULT 'APROVADO',
    ADD CONSTRAINT chk_usuario_status_cadastro CHECK (status_cadastro IN ('PENDENTE', 'APROVADO'));

-- Talhão a que o RTV tem acesso.
UPDATE usuarios SET talhao_id = NULL
WHERE talhao_id IS NOT NULL AND talhao_id NOT IN (SELECT id FROM talhoes);
ALTER TABLE usuarios ADD CONSTRAINT fk_usuario_talhao FOREIGN KEY (talhao_id)
    REFERENCES talhoes(id) ON DELETE SET NULL;

-- O app cadastra fazenda sem informar a cultura.
ALTER TABLE fazendas ALTER COLUMN cultura DROP NOT NULL;

-- Registros excluídos, para o pull avisar os outros aparelhos.
CREATE TABLE sync_exclusoes (
    id           BIGSERIAL PRIMARY KEY,
    entity_type  VARCHAR(50) NOT NULL,
    remote_id    BIGINT      NOT NULL,
    produtor_id  BIGINT,
    talhao_id    BIGINT,
    excluido_em  TIMESTAMP   NOT NULL
);
CREATE INDEX idx_sync_exclusao_data ON sync_exclusoes(excluido_em);

-- Índices que faltavam e índices já cobertos por outros.
CREATE INDEX idx_inspecao_atualizacao ON inspecoes_campo(atualizado_em);
CREATE INDEX idx_evento_rtv ON eventos_manejo(rtv_id);
DROP INDEX idx_usuario_email;
DROP INDEX idx_sync_mapping_local;
DROP INDEX idx_sync_mapping_device;
