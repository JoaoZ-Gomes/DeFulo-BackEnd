-- V17: contagem por ponto e nível de controle de cada praga do laudo, em JSON. Nulo se não houve amostragem.
ALTER TABLE inspecoes_campo ADD COLUMN amostragens TEXT;
