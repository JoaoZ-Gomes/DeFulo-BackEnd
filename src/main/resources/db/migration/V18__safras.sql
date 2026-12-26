-- V18: safras do talhão. Eventos e laudos novos entram na safra aberta; os antigos ficam sem safra.
CREATE TABLE safras (
    id               BIGSERIAL PRIMARY KEY,
    talhao_id        BIGINT           NOT NULL,
    cultura          VARCHAR(50)      NOT NULL,
    cultivar         VARCHAR(100),
    data_plantio     DATE             NOT NULL,
    area_ha          DOUBLE PRECISION NOT NULL,
    encerrada_em     DATE,
    producao_kg      DOUBLE PRECISION,
    data_criacao     TIMESTAMP        NOT NULL,
    data_atualizacao TIMESTAMP        NOT NULL,

    CONSTRAINT fk_safra_talhao FOREIGN KEY (talhao_id) REFERENCES talhoes(id) ON DELETE RESTRICT,
    CONSTRAINT chk_safra_encerrada CHECK ((encerrada_em IS NULL) = (producao_kg IS NULL))
);
-- Uma safra aberta por talhão.
CREATE UNIQUE INDEX uk_safra_aberta ON safras(talhao_id) WHERE encerrada_em IS NULL;
CREATE INDEX idx_safra_talhao ON safras(talhao_id);
CREATE INDEX idx_safra_atualizacao ON safras(data_atualizacao);

-- Excluir a safra não apaga o que foi registrado nela.
ALTER TABLE eventos_manejo
    ADD COLUMN custo NUMERIC(14, 2),
    ADD COLUMN safra_id BIGINT,
    ADD CONSTRAINT fk_evento_safra FOREIGN KEY (safra_id) REFERENCES safras(id) ON DELETE SET NULL;
CREATE INDEX idx_evento_safra ON eventos_manejo(safra_id);

ALTER TABLE inspecoes_campo
    ADD COLUMN safra_id BIGINT,
    ADD CONSTRAINT fk_inspecao_safra FOREIGN KEY (safra_id) REFERENCES safras(id) ON DELETE SET NULL;
CREATE INDEX idx_inspecao_safra ON inspecoes_campo(safra_id);
