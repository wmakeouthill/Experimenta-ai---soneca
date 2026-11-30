package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import com.snackbar.orquestrador.IntegracaoBase;

class StatusLojaStreamPorUnidadeIntegrationTest extends IntegracaoBase {

    @Test
    void streamSoRecebeMudancaDaPropriaUnidade() throws Exception {
        criarUnidadeTeste(true);

        MvcResult a = mvc.perform(get("/api/public/status-loja/stream"))
                .andExpect(request().asyncStarted())
                .andReturn();
        MvcResult b = mvc.perform(get("/api/public/status-loja/stream").param("unidade", UNIDADE_TESTE_ID))
                .andExpect(request().asyncStarted())
                .andReturn();

        String conteudoA = a.getResponse().getContentAsString();
        String conteudoB = b.getResponse().getContentAsString();
        assertTrue(conteudoA.contains("FECHADA"), conteudoA);
        assertTrue(conteudoB.contains("FECHADA"), conteudoB);

        abrirSessao(loginAdminNa(UNIDADE_TESTE_ID));

        conteudoA = a.getResponse().getContentAsString();
        conteudoB = b.getResponse().getContentAsString();
        assertTrue(conteudoB.contains("ABERTA"), conteudoB);
        assertFalse(conteudoA.contains("ABERTA"), conteudoA);
    }

    @Test
    void streamComUnidadeInvalidaDa400() throws Exception {
        mvc.perform(get("/api/public/status-loja/stream").param("unidade", "nao-existe"))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason("Unidade inválida"));
    }
}
