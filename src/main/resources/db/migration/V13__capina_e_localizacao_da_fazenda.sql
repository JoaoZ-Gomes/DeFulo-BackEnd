-- O app registra capina, mas a restrição recusava o tipo.
ALTER TABLE eventos_manejo DROP CONSTRAINT chk_evento_tipo;
ALTER TABLE eventos_manejo ADD CONSTRAINT chk_evento_tipo
    CHECK (tipo IN ('IRRIGACAO', 'ADUBACAO', 'APLICACAO', 'PLANTIO', 'COLHEITA', 'CAPINA'));

-- Nulo: nunca informada. Vazio: apagada pelo usuário.
ALTER TABLE fazendas ADD COLUMN localizacao VARCHAR(200);
