-- V16: registro no CREA, que identifica o responsável no laudo. Nulo até a pessoa informar.
ALTER TABLE usuarios ADD COLUMN crea VARCHAR(30);
