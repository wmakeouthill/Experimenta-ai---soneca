package com.snackbar.orquestrador.migracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;

import com.snackbar.orquestrador.IntegracaoBase;

class MigracoesUnidadeIntegrationTest extends IntegracaoBase {

    private static final String APOTEOSE = "00000000-0000-0000-0000-000000000001";

    @Test
    void unidadesSaoApoteoseELaureano() {
        List<Map<String, Object>> linhas = jdbc.queryForList(
                "SELECT id, slug, nome, ativa FROM unidades WHERE id IN (?, ?) ORDER BY slug",
                APOTEOSE, LAUREANO_ID);

        assertThat(linhas).hasSize(2);
        assertThat(linhas.get(0))
                .containsEntry("id", APOTEOSE)
                .containsEntry("slug", "apoteose")
                .containsEntry("nome", "Praça da Apoteose")
                .containsEntry("ativa", Boolean.TRUE);
        assertThat(linhas.get(1))
                .containsEntry("id", LAUREANO_ID)
                .containsEntry("slug", "laureano")
                .containsEntry("nome", "Praça da Laureano")
                .containsEntry("ativa", Boolean.TRUE);
    }

    @Test
    void todaTabelaPorUnidadeTemUnidadeIdObrigatorioSemDefault() {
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
                    || coluna.get("COLUMN_DEFAULT") != null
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
                    "SELECT COUNT(*) FROM " + tabela + " WHERE unidade_id NOT IN (?, ?)",
                    Integer.class,
                    APOTEOSE, LAUREANO_ID);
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

    @Test
    void numeroDeMesaENomeDeEstoqueSaoUnicosPorUnidade() {
        assertIndiceUnico("mesas", "uq_mesas_unidade_numero", "unidade_id", "numero");
        assertIndiceAusente("mesas", "numero");
        assertIndiceUnico("itens_estoque", "uq_itens_estoque_unidade_nome", "unidade_id", "nome");
        assertIndiceAusente("itens_estoque", "idx_itens_estoque_nome_unique");
        assertIndiceUnico("mesas", "qr_code_token", "qr_code_token");
    }

    @Test
    void mesmaMesaPodeExistirEmDuasUnidadesNuncaDuasVezesNaMesma() {
        String unidadeTeste = "00000000-0000-0000-0000-0000000000ff";
        String mesaApoteose = "00000000-0000-0000-0000-000000000071";
        String mesaTeste = "00000000-0000-0000-0000-000000000072";
        String mesaRepetida = "00000000-0000-0000-0000-000000000073";
        try {
            jdbc.update(
                    "INSERT INTO unidades (id, slug, nome, ativa) VALUES (?, 'teste-1a', 'Teste 1A', TRUE)",
                    unidadeTeste);
            assertThatCode(() -> inserirMesa(mesaApoteose, "token-mesa-apoteose-7", APOTEOSE))
                    .doesNotThrowAnyException();
            assertThatCode(() -> inserirMesa(mesaTeste, "token-mesa-teste-7", unidadeTeste))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> inserirMesa(mesaRepetida, "token-mesa-apoteose-7b", APOTEOSE))
                    .isInstanceOf(DuplicateKeyException.class);
        } finally {
            jdbc.update("DELETE FROM mesas WHERE id IN (?, ?, ?)", mesaApoteose, mesaTeste, mesaRepetida);
            jdbc.update("DELETE FROM unidades WHERE id = ?", unidadeTeste);
        }
    }

    @Test
    void configDePagamentoEUmaPorUnidadeEAAtualFicaComAApoteose() {
        Integer tamanho = jdbc.queryForObject(
                "SELECT CHARACTER_MAXIMUM_LENGTH FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = 'configuracao_pagamento' "
                        + "AND column_name = 'id'",
                Integer.class);
        assertThat(tamanho).isEqualTo(36);
        assertIndiceUnico("configuracao_pagamento", "uq_configuracao_pagamento_unidade", "unidade_id");

        List<Map<String, Object>> linhas = jdbc.queryForList(
                "SELECT unidade_id FROM configuracao_pagamento WHERE id = 'DEFAULT'");
        assertThat(linhas).hasSize(1);
        assertThat(linhas.get(0)).containsEntry("unidade_id", APOTEOSE);
    }

    @Test
    void configDeImpressoraEAnimacaoContinuamAceitandoVariasLinhas() {
        for (String tabela : List.of("config_impressora", "config_animacao")) {
            Integer unicos = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.statistics "
                            + "WHERE table_schema = DATABASE() AND table_name = ? "
                            + "AND column_name = 'unidade_id' AND non_unique = 0",
                    Integer.class,
                    tabela);
            assertThat(unicos).isZero();
        }
    }

    @Test
    void laureanoTemConfigDePagamentoDesligada() {
        List<Map<String, Object>> linhas = jdbc.queryForList(
                "SELECT id, pix_totem_ativo, cartao_totem_ativo, pix_mesa_ativo, cartao_mesa_ativo, modo_mesa "
                        + "FROM configuracao_pagamento WHERE unidade_id = ?", LAUREANO_ID);
        assertThat(linhas).hasSize(1);
        assertThat(linhas.get(0))
                .containsEntry("id", LAUREANO_ID)
                .containsEntry("pix_totem_ativo", false)
                .containsEntry("cartao_totem_ativo", false)
                .containsEntry("pix_mesa_ativo", false)
                .containsEntry("cartao_mesa_ativo", false)
                .containsEntry("modo_mesa", "PRE_PAGO");
    }

    @Test
    void insertSemUnidadeIdFalha() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO categorias (id, nome, ativa, created_at, updated_at) VALUES (?, 'X', TRUE, NOW(), NOW())",
                UUID.randomUUID().toString())).isInstanceOf(DataAccessException.class);
    }

    private void inserirMesa(String id, String qrCodeToken, String unidadeId) {
        jdbc.update(
                "INSERT INTO mesas "
                        + "(id, numero, nome, qr_code_token, ativa, created_at, updated_at, piso, unidade_id) "
                        + "VALUES (?, 7, 'Mesa 7', ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'TERREO', ?)",
                id,
                qrCodeToken,
                unidadeId);
    }

    private void assertIndiceUnico(String tabela, String indice, String... colunas) {
        List<Map<String, Object>> linhas = jdbc.queryForList(
                "SELECT NON_UNIQUE, SEQ_IN_INDEX, COLUMN_NAME FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ? "
                        + "ORDER BY SEQ_IN_INDEX",
                tabela,
                indice);
        assertThat(linhas).hasSize(colunas.length);
        for (int i = 0; i < colunas.length; i++) {
            Map<String, Object> linha = linhas.get(i);
            assertThat(inteiro(linha.get("NON_UNIQUE"))).isZero();
            assertThat(inteiro(linha.get("SEQ_IN_INDEX"))).isEqualTo(i + 1);
            assertThat(linha).containsEntry("COLUMN_NAME", colunas[i]);
        }
    }

    private void assertIndiceAusente(String tabela, String indice) {
        Integer quantidade = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?",
                Integer.class,
                tabela,
                indice);
        assertThat(quantidade).isZero();
    }

    private static int inteiro(Object valor) {
        assertThat(valor).isInstanceOf(Number.class);
        return ((Number) valor).intValue();
    }
}
