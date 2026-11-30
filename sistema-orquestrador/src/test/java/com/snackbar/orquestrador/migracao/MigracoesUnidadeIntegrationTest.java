package com.snackbar.orquestrador.migracao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.snackbar.orquestrador.IntegracaoBase;

class MigracoesUnidadeIntegrationTest extends IntegracaoBase {

    private static final String APOTEOSE = "00000000-0000-0000-0000-000000000001";

    @Test
    void unidadesTemSoAApoteose() {
        List<Map<String, Object>> linhas = jdbc.queryForList(
                "SELECT id, slug, nome, ativa FROM unidades");

        assertThat(linhas).hasSize(1);
        assertThat(linhas.get(0))
                .containsEntry("id", APOTEOSE)
                .containsEntry("slug", "apoteose")
                .containsEntry("nome", "Praça da Apoteose")
                .containsEntry("ativa", Boolean.TRUE);
    }

    @Test
    void todaTabelaPorUnidadeTemUnidadeIdObrigatorioComDefaultApoteose() {
        List<String> falhas = new ArrayList<>();
        for (String tabela : TABELAS_POR_UNIDADE) {
            List<Map<String, Object>> colunas = jdbc.queryForList(
                    "SELECT IS_NULLABLE, COLUMN_DEFAULT, CHARACTER_MAXIMUM_LENGTH, COLLATION_NAME "
                            + "FROM information_schema.columns "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = 'unidade_id'",
                    tabela);
            if (colunas.isEmpty()) {
                falhas.add(tabela);
                continue;
            }
            Map<String, Object> coluna = colunas.get(0);
            Object tamanho = coluna.get("CHARACTER_MAXIMUM_LENGTH");
            boolean tamanho36 = tamanho instanceof Number && ((Number) tamanho).intValue() == 36;
            if (!"NO".equals(coluna.get("IS_NULLABLE"))
                    || !APOTEOSE.equals(coluna.get("COLUMN_DEFAULT"))
                    || !tamanho36
                    || !"utf8mb4_unicode_ci".equals(coluna.get("COLLATION_NAME"))) {
                falhas.add(tabela);
            }
        }
        assertThat(falhas).isEmpty();
    }

    @Test
    void todaTabelaPorUnidadeTemIndiceEFkParaUnidades() {
        List<String> falhas = new ArrayList<>();
        for (String tabela : TABELAS_POR_UNIDADE) {
            Integer fks = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.key_column_usage "
                            + "WHERE table_schema = DATABASE() AND table_name = ? "
                            + "AND constraint_name = ? AND column_name = 'unidade_id' "
                            + "AND referenced_table_name = 'unidades'",
                    Integer.class,
                    tabela,
                    "fk_" + tabela + "_unidade");
            Integer indices = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.statistics "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?",
                    Integer.class,
                    tabela,
                    "idx_" + tabela + "_unidade");
            if (fks == null || fks < 1 || indices == null || indices < 1) {
                falhas.add(tabela);
            }
        }
        assertThat(falhas).isEmpty();
    }

    @Test
    void linhasQueExistiamAntesDaMigracaoFicamNaApoteose() {
        List<String> falhas = new ArrayList<>();
        for (String tabela : List.of("configuracao_pagamento", "config_animacao")) {
            Integer colunas = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.columns "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = 'unidade_id'",
                    Integer.class,
                    tabela);
            if (colunas == null || colunas < 1) {
                falhas.add(tabela);
                continue;
            }
            Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM " + tabela, Integer.class);
            Integer fora = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM " + tabela + " WHERE unidade_id <> ?",
                    Integer.class,
                    APOTEOSE);
            if (total == null || total < 1 || fora == null || fora != 0) {
                falhas.add(tabela);
            }
        }
        assertThat(falhas).isEmpty();
    }

    @Test
    void nenhumaTabelaGlobalGanhaUnidadeId() {
        List<String> falhas = new ArrayList<>();
        for (String tabela : List.of(
                "usuarios",
                "clientes",
                "idempotency_keys",
                "numero_pedido_sequence",
                "auditoria_pagamentos")) {
            Integer colunas = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.columns "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = 'unidade_id'",
                    Integer.class,
                    tabela);
            if (colunas != null && colunas > 0) {
                falhas.add(tabela);
            }
        }
        assertThat(falhas).isEmpty();
    }
}
