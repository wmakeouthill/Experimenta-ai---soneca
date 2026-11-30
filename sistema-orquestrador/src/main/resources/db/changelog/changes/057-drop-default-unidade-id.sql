--liquibase formatted sql

--changeset snackbar:057-drop-default-categorias
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'categorias' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE categorias ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE categorias ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-produtos
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'produtos' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE produtos ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE produtos ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-adicionais
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'adicionais' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE adicionais ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE adicionais ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-produtos_adicionais
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'produtos_adicionais' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE produtos_adicionais ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE produtos_adicionais ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-itens_estoque
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'itens_estoque' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE itens_estoque ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE itens_estoque ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-mesas
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'mesas' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE mesas ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE mesas ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-pedidos
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'pedidos' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE pedidos ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE pedidos ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-pedidos_pendentes_mesa
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'pedidos_pendentes_mesa' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE pedidos_pendentes_mesa ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE pedidos_pendentes_mesa ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-contas_mesa
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'contas_mesa' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE contas_mesa ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE contas_mesa ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-sessoes_trabalho
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sessoes_trabalho' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE sessoes_trabalho ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE sessoes_trabalho ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-movimentacoes_caixa
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'movimentacoes_caixa' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE movimentacoes_caixa ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE movimentacoes_caixa ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-pagamentos
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE pagamentos ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE pagamentos ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-configuracao_pagamento
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'configuracao_pagamento' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE configuracao_pagamento ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE configuracao_pagamento ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-config_impressora
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'config_impressora' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE config_impressora ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE config_impressora ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-config_animacao
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'config_animacao' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE config_animacao ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE config_animacao ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-historico_conversas_chat
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'historico_conversas_chat' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE historico_conversas_chat ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE historico_conversas_chat ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-cliente_favoritos
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'cliente_favoritos' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE cliente_favoritos ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE cliente_favoritos ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

--changeset snackbar:057-drop-default-cliente_avaliacoes
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'cliente_avaliacoes' AND column_name = 'unidade_id' AND column_default IS NOT NULL

ALTER TABLE cliente_avaliacoes ALTER COLUMN unidade_id DROP DEFAULT;

--rollback ALTER TABLE cliente_avaliacoes ALTER COLUMN unidade_id SET DEFAULT '00000000-0000-0000-0000-000000000001';

