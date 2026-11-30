--liquibase formatted sql

--changeset snackbar:055-config-pagamento-por-unidade
--comment: Alarga o id da configuração de pagamento e a torna única por unidade
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'configuracao_pagamento' AND index_name = 'uq_configuracao_pagamento_unidade'

ALTER TABLE configuracao_pagamento MODIFY id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL, ADD UNIQUE INDEX uq_configuracao_pagamento_unidade (unidade_id);

--rollback ALTER TABLE configuracao_pagamento DROP INDEX uq_configuracao_pagamento_unidade, MODIFY id VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL;
