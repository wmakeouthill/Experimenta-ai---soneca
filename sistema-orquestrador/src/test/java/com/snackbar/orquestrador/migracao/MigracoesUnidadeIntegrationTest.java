package com.snackbar.orquestrador.migracao;

import static org.assertj.core.api.Assertions.assertThat;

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
}
