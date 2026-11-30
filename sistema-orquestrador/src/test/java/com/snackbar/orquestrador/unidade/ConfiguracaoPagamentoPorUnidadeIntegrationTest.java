package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

class ConfiguracaoPagamentoPorUnidadeIntegrationTest extends IntegracaoBase {

    private static final String CONFIG = "/api/admin/pagamentos/config";

    @Test
    void cadaUnidadeTemSuaConfig() throws Exception {
        criarUnidadeTeste(true);
        String antes = corpo(loginAdmin());
        String tokenTeste = loginAdminNa(UNIDADE_TESTE_ID);

        mvc.perform(put(CONFIG)
                .header("Authorization", "Bearer " + tokenTeste)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "pixTotemAtivo", true,
                        "cartaoTotemAtivo", false,
                        "pixMesaAtivo", true,
                        "cartaoMesaAtivo", false,
                        "modoMesa", "POS_PAGO"))))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get(CONFIG).header("Authorization", "Bearer " + tokenTeste))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pixTotemAtivo").value(true))
                .andExpect(jsonPath("$.cartaoTotemAtivo").value(false))
                .andExpect(jsonPath("$.pixMesaAtivo").value(true))
                .andExpect(jsonPath("$.cartaoMesaAtivo").value(false))
                .andExpect(jsonPath("$.modoMesa").value("POS_PAGO"));

        assertEquals(antes, corpo(loginAdmin()));
        assertEquals(UNIDADE_TESTE_ID, jdbc.queryForObject(
                "SELECT id FROM configuracao_pagamento WHERE unidade_id = ?",
                String.class, UNIDADE_TESTE_ID));
        assertEquals(Unidades.APOTEOSE_ID, jdbc.queryForObject(
                "SELECT unidade_id FROM configuracao_pagamento WHERE id = 'DEFAULT'",
                String.class));
    }

    @Test
    void unidadeSemConfigLeOPadraoDesligado() throws Exception {
        criarUnidadeTeste(true);

        mvc.perform(get(CONFIG).header("Authorization", "Bearer " + loginAdminNa(UNIDADE_TESTE_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pixTotemAtivo").value(false))
                .andExpect(jsonPath("$.cartaoTotemAtivo").value(false))
                .andExpect(jsonPath("$.pixMesaAtivo").value(false))
                .andExpect(jsonPath("$.cartaoMesaAtivo").value(false))
                .andExpect(jsonPath("$.modoMesa").value("PRE_PAGO"));
    }

    private String corpo(String token) throws Exception {
        return mvc.perform(get(CONFIG).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }
}
