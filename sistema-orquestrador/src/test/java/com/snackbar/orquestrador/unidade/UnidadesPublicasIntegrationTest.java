package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.snackbar.kernel.unidade.CatalogoUnidades;
import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

class UnidadesPublicasIntegrationTest extends IntegracaoBase {

    @Autowired
    private CatalogoUnidades catalogo;

    @Test
    void listaSoAsAtivasSemLogin() throws Exception {
        criarUnidadeTeste(false);

        mvc.perform(get("/api/public/unidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(Unidades.APOTEOSE_ID))
                .andExpect(jsonPath("$[0].slug").value("apoteose"))
                .andExpect(jsonPath("$[0].nome").value("Praça da Apoteose"))
                .andExpect(jsonPath("$[1].id").value(LAUREANO_ID))
                .andExpect(jsonPath("$[1].slug").value("laureano"))
                .andExpect(jsonPath("$[1].nome").value("Praça da Laureano"));
    }

    @Test
    void buscarAtivaSoAchaUnidadeAtiva() {
        criarUnidadeTeste(false);

        assertEquals("apoteose", catalogo.buscarAtiva(Unidades.APOTEOSE_ID).orElseThrow().slug());
        assertTrue(catalogo.buscarAtiva(UNIDADE_TESTE_ID).isEmpty());
        assertTrue(catalogo.buscarAtiva("nao-existe").isEmpty());
        assertTrue(catalogo.buscarAtiva(null).isEmpty());
        assertEquals(Unidades.APOTEOSE_ID, catalogo.padraoId());
    }
}
