--liquibase formatted sql

--changeset snackbar:054-mesas-unico-por-unidade
--comment: Torna o número da mesa único por unidade
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'mesas' AND index_name = 'uq_mesas_unidade_numero'

ALTER TABLE mesas DROP INDEX numero, ADD UNIQUE INDEX uq_mesas_unidade_numero (unidade_id, numero);

--rollback ALTER TABLE mesas DROP INDEX uq_mesas_unidade_numero, ADD UNIQUE INDEX numero (numero);

--changeset snackbar:054-estoque-unico-por-unidade
--comment: Torna o nome do item de estoque único por unidade
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'itens_estoque' AND index_name = 'uq_itens_estoque_unidade_nome'

ALTER TABLE itens_estoque DROP INDEX idx_itens_estoque_nome_unique, ADD UNIQUE INDEX uq_itens_estoque_unidade_nome (unidade_id, nome);

--rollback ALTER TABLE itens_estoque DROP INDEX uq_itens_estoque_unidade_nome, ADD UNIQUE INDEX idx_itens_estoque_nome_unique (nome);
