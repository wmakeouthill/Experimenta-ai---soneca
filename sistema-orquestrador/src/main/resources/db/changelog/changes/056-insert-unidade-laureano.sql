--liquibase formatted sql

--changeset snackbar:056-insert-unidade-laureano
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM unidades WHERE id = '00000000-0000-0000-0000-000000000002'

INSERT INTO unidades (id, slug, nome, ativa, created_at, updated_at)
VALUES ('00000000-0000-0000-0000-000000000002', 'laureano', 'Praça da Laureano', TRUE, NOW(), NOW());

--rollback DELETE FROM unidades WHERE id = '00000000-0000-0000-0000-000000000002';

--changeset snackbar:056-config-pagamento-laureano
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM configuracao_pagamento WHERE unidade_id = '00000000-0000-0000-0000-000000000002'

INSERT INTO configuracao_pagamento (id, unidade_id, pix_totem_ativo, cartao_totem_ativo, pix_mesa_ativo, cartao_mesa_ativo, modo_mesa, updated_at)
VALUES ('00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000002', FALSE, FALSE, FALSE, FALSE, 'PRE_PAGO', NOW());

--rollback DELETE FROM configuracao_pagamento WHERE unidade_id = '00000000-0000-0000-0000-000000000002';
