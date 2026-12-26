-- V15: produtos, dose e carência das aplicações, em JSON. Nulo em eventos antigos e de outros tipos.
ALTER TABLE eventos_manejo ADD COLUMN aplicacao TEXT;
