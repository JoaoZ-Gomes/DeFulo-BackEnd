-- Dados que o app já coletava e que se perdiam no envio.
-- Aceitam nulo: não há como saber esses valores nos eventos antigos.
ALTER TABLE eventos_manejo ADD COLUMN quantidade_informada VARCHAR(100);
ALTER TABLE eventos_manejo ADD COLUMN responsavel VARCHAR(100);
ALTER TABLE eventos_manejo ADD COLUMN status VARCHAR(20);

ALTER TABLE eventos_manejo ADD CONSTRAINT ck_eventos_manejo_status
    CHECK (status IN ('PENDENTE', 'EXECUTADO', 'CANCELADO'));
