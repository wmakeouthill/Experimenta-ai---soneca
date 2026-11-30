package com.snackbar.orquestrador.unidade;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

class MesaPublicaComUnidadeIntegrationTest extends IntegracaoBase {

    @Test
    void mesaDaApoteoseDevolveAUnidade() throws Exception {
        MesaCriada mesa = criarMesa(loginAdmin(), 91);

        mvc.perform(get("/api/public/mesa/" + mesa.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value(91))
                .andExpect(jsonPath("$.mesa").doesNotExist())
                .andExpect(jsonPath("$.unidadeId").value(Unidades.APOTEOSE_ID))
                .andExpect(jsonPath("$.unidadeNome").value("Praça da Apoteose"));
    }

    @Test
    void mesaDeOutraUnidadeDevolveAUnidadeDela() throws Exception {
        criarUnidadeTeste(true);
        MesaCriada mesa = criarMesa(loginAdminNa(UNIDADE_TESTE_ID), 92);

        mvc.perform(get("/api/public/mesa/" + mesa.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadeId").value(UNIDADE_TESTE_ID))
                .andExpect(jsonPath("$.unidadeNome").value("Unidade Teste"));
    }

    @Test
    void mesaDeUnidadeDesativadaDa404() throws Exception {
        criarUnidadeTeste(true);
        MesaCriada mesa = criarMesa(loginAdminNa(UNIDADE_TESTE_ID), 92);
        jdbc.update("UPDATE unidades SET ativa = FALSE WHERE id = ?", UNIDADE_TESTE_ID);

        mvc.perform(get("/api/public/mesa/" + mesa.token()))
                .andExpect(status().isNotFound());
    }
}
