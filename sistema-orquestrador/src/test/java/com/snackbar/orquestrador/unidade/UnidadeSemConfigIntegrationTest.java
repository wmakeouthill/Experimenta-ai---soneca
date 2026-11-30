package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

class UnidadeSemConfigIntegrationTest extends IntegracaoBase {

    private String adm;
    private String t;

    @BeforeEach
    void preparar() throws Exception {
        criarUnidadeTeste(true);
        adm = loginAdmin();
        t = loginAdminNa(UNIDADE_TESTE_ID);
    }

    @Test
    void impressoraSemConfigDa404() throws Exception {
        mvc.perform(get("/api/impressao/configuracao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + t))
                .andExpect(status().isNotFound());
    }

    @Test
    void animacaoSemConfigCriaAPadraoNaUnidade() throws Exception {
        String sql = "SELECT COUNT(*) FROM config_animacao WHERE unidade_id = ?";
        Integer antes = jdbc.queryForObject(sql, Integer.class, Unidades.APOTEOSE_ID);

        mvc.perform(get("/api/config-animacao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.animacaoAtivada").value(true))
                .andExpect(jsonPath("$.intervaloAnimacao").value(30))
                .andExpect(jsonPath("$.duracaoAnimacao").value(6));

        assertEquals(1, jdbc.queryForObject(sql, Integer.class, UNIDADE_TESTE_ID));
        assertEquals(antes, jdbc.queryForObject(sql, Integer.class, Unidades.APOTEOSE_ID));
    }
}
