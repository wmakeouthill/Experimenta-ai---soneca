--liquibase formatted sql

--changeset snackbar:052-create-unidades
--comment: Cria a tabela de unidades
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'unidades'

CREATE TABLE unidades (
    id VARCHAR(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL PRIMARY KEY,
    slug VARCHAR(30) NOT NULL,
    nome VARCHAR(100) NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_unidades_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--rollback DROP TABLE unidades;

--changeset snackbar:052-insert-unidade-apoteose
--comment: Cadastra a unidade Praça da Apoteose
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM unidades WHERE id = '00000000-0000-0000-0000-000000000001'

INSERT INTO unidades (id, slug, nome, ativa)
VALUES ('00000000-0000-0000-0000-000000000001', 'apoteose', 'Praça da Apoteose', TRUE);

--rollback DELETE FROM unidades WHERE id = '00000000-0000-0000-0000-000000000001';
