--liquibase formatted sql

--changeset snackbar:053-unidade-id-categorias
--comment: Adiciona unidade_id em categorias com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'categorias' AND column_name = 'unidade_id'

ALTER TABLE categorias
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_categorias_unidade (unidade_id),
    ADD CONSTRAINT fk_categorias_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE categorias DROP FOREIGN KEY fk_categorias_unidade, DROP INDEX idx_categorias_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-produtos
--comment: Adiciona unidade_id em produtos com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'produtos' AND column_name = 'unidade_id'

ALTER TABLE produtos
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_produtos_unidade (unidade_id),
    ADD CONSTRAINT fk_produtos_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE produtos DROP FOREIGN KEY fk_produtos_unidade, DROP INDEX idx_produtos_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-adicionais
--comment: Adiciona unidade_id em adicionais com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'adicionais' AND column_name = 'unidade_id'

ALTER TABLE adicionais
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_adicionais_unidade (unidade_id),
    ADD CONSTRAINT fk_adicionais_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE adicionais DROP FOREIGN KEY fk_adicionais_unidade, DROP INDEX idx_adicionais_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-produtos_adicionais
--comment: Adiciona unidade_id em produtos_adicionais com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'produtos_adicionais' AND column_name = 'unidade_id'

ALTER TABLE produtos_adicionais
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_produtos_adicionais_unidade (unidade_id),
    ADD CONSTRAINT fk_produtos_adicionais_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE produtos_adicionais DROP FOREIGN KEY fk_produtos_adicionais_unidade, DROP INDEX idx_produtos_adicionais_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-itens_estoque
--comment: Adiciona unidade_id em itens_estoque com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'itens_estoque' AND column_name = 'unidade_id'

ALTER TABLE itens_estoque
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_itens_estoque_unidade (unidade_id),
    ADD CONSTRAINT fk_itens_estoque_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE itens_estoque DROP FOREIGN KEY fk_itens_estoque_unidade, DROP INDEX idx_itens_estoque_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-mesas
--comment: Adiciona unidade_id em mesas com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'mesas' AND column_name = 'unidade_id'

ALTER TABLE mesas
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_mesas_unidade (unidade_id),
    ADD CONSTRAINT fk_mesas_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE mesas DROP FOREIGN KEY fk_mesas_unidade, DROP INDEX idx_mesas_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-pedidos
--comment: Adiciona unidade_id em pedidos com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'pedidos' AND column_name = 'unidade_id'

ALTER TABLE pedidos
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_pedidos_unidade (unidade_id),
    ADD CONSTRAINT fk_pedidos_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE pedidos DROP FOREIGN KEY fk_pedidos_unidade, DROP INDEX idx_pedidos_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-pedidos_pendentes_mesa
--comment: Adiciona unidade_id em pedidos_pendentes_mesa com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'pedidos_pendentes_mesa' AND column_name = 'unidade_id'

ALTER TABLE pedidos_pendentes_mesa
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_pedidos_pendentes_mesa_unidade (unidade_id),
    ADD CONSTRAINT fk_pedidos_pendentes_mesa_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE pedidos_pendentes_mesa DROP FOREIGN KEY fk_pedidos_pendentes_mesa_unidade, DROP INDEX idx_pedidos_pendentes_mesa_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-contas_mesa
--comment: Adiciona unidade_id em contas_mesa com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'contas_mesa' AND column_name = 'unidade_id'

ALTER TABLE contas_mesa
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_contas_mesa_unidade (unidade_id),
    ADD CONSTRAINT fk_contas_mesa_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE contas_mesa DROP FOREIGN KEY fk_contas_mesa_unidade, DROP INDEX idx_contas_mesa_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-sessoes_trabalho
--comment: Adiciona unidade_id em sessoes_trabalho com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sessoes_trabalho' AND column_name = 'unidade_id'

ALTER TABLE sessoes_trabalho
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_sessoes_trabalho_unidade (unidade_id),
    ADD CONSTRAINT fk_sessoes_trabalho_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE sessoes_trabalho DROP FOREIGN KEY fk_sessoes_trabalho_unidade, DROP INDEX idx_sessoes_trabalho_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-movimentacoes_caixa
--comment: Adiciona unidade_id em movimentacoes_caixa com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'movimentacoes_caixa' AND column_name = 'unidade_id'

ALTER TABLE movimentacoes_caixa
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_movimentacoes_caixa_unidade (unidade_id),
    ADD CONSTRAINT fk_movimentacoes_caixa_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE movimentacoes_caixa DROP FOREIGN KEY fk_movimentacoes_caixa_unidade, DROP INDEX idx_movimentacoes_caixa_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-pagamentos
--comment: Adiciona unidade_id em pagamentos com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND column_name = 'unidade_id'

ALTER TABLE pagamentos
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_pagamentos_unidade (unidade_id),
    ADD CONSTRAINT fk_pagamentos_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE pagamentos DROP FOREIGN KEY fk_pagamentos_unidade, DROP INDEX idx_pagamentos_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-configuracao_pagamento
--comment: Adiciona unidade_id em configuracao_pagamento com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'configuracao_pagamento' AND column_name = 'unidade_id'

ALTER TABLE configuracao_pagamento
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_configuracao_pagamento_unidade (unidade_id),
    ADD CONSTRAINT fk_configuracao_pagamento_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE configuracao_pagamento DROP FOREIGN KEY fk_configuracao_pagamento_unidade, DROP INDEX idx_configuracao_pagamento_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-config_impressora
--comment: Adiciona unidade_id em config_impressora com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'config_impressora' AND column_name = 'unidade_id'

ALTER TABLE config_impressora
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_config_impressora_unidade (unidade_id),
    ADD CONSTRAINT fk_config_impressora_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE config_impressora DROP FOREIGN KEY fk_config_impressora_unidade, DROP INDEX idx_config_impressora_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-config_animacao
--comment: Adiciona unidade_id em config_animacao com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'config_animacao' AND column_name = 'unidade_id'

ALTER TABLE config_animacao
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_config_animacao_unidade (unidade_id),
    ADD CONSTRAINT fk_config_animacao_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE config_animacao DROP FOREIGN KEY fk_config_animacao_unidade, DROP INDEX idx_config_animacao_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-historico_conversas_chat
--comment: Adiciona unidade_id em historico_conversas_chat com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'historico_conversas_chat' AND column_name = 'unidade_id'

ALTER TABLE historico_conversas_chat
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_historico_conversas_chat_unidade (unidade_id),
    ADD CONSTRAINT fk_historico_conversas_chat_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE historico_conversas_chat DROP FOREIGN KEY fk_historico_conversas_chat_unidade, DROP INDEX idx_historico_conversas_chat_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-cliente_favoritos
--comment: Adiciona unidade_id em cliente_favoritos com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'cliente_favoritos' AND column_name = 'unidade_id'

ALTER TABLE cliente_favoritos
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_cliente_favoritos_unidade (unidade_id),
    ADD CONSTRAINT fk_cliente_favoritos_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE cliente_favoritos DROP FOREIGN KEY fk_cliente_favoritos_unidade, DROP INDEX idx_cliente_favoritos_unidade, DROP COLUMN unidade_id;

--changeset snackbar:053-unidade-id-cliente_avaliacoes
--comment: Adiciona unidade_id em cliente_avaliacoes com índice e chave estrangeira para unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'cliente_avaliacoes' AND column_name = 'unidade_id'

ALTER TABLE cliente_avaliacoes
    ADD COLUMN unidade_id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001',
    ADD INDEX idx_cliente_avaliacoes_unidade (unidade_id),
    ADD CONSTRAINT fk_cliente_avaliacoes_unidade FOREIGN KEY (unidade_id) REFERENCES unidades(id);

--rollback ALTER TABLE cliente_avaliacoes DROP FOREIGN KEY fk_cliente_avaliacoes_unidade, DROP INDEX idx_cliente_avaliacoes_unidade, DROP COLUMN unidade_id;
