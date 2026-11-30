package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import com.snackbar.autenticacao.infrastructure.services.JwtServiceImpl;
import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

import io.jsonwebtoken.Claims;

class LoginComUnidadeIntegrationTest extends IntegracaoBase {

    @Autowired
    private JwtServiceImpl jwtService;

    @Test
    void loginSemUnidadeEntraNaPadrao() throws Exception {
        String corpo = logar(Map.of(
                "emailOuUsuario", "admin@snackbar.com",
                "senha", "admin123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidade.id").value(Unidades.APOTEOSE_ID))
                .andExpect(jsonPath("$.unidade.nome").value("Praça da Apoteose"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Claims claims = claimsDo(corpo);
        assertEquals(Unidades.APOTEOSE_ID, claims.get("unidade", String.class));
        assertEquals("Praça da Apoteose", claims.get("unidadeNome", String.class));
    }

    @Test
    void loginComUnidadeAtivaLevaElaNoToken() throws Exception {
        criarUnidadeTeste(true);

        String corpo = logar(Map.of(
                "emailOuUsuario", "admin@snackbar.com",
                "senha", "admin123",
                "unidadeId", UNIDADE_TESTE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidade.slug").value("teste"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(UNIDADE_TESTE_ID, claimsDo(corpo).get("unidade", String.class));
    }

    @Test
    void loginComUnidadeInexistenteOuInativaDa400() throws Exception {
        logar(Map.of(
                "emailOuUsuario", "admin@snackbar.com",
                "senha", "admin123",
                "unidadeId", "nao-existe"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unidade inválida"));

        criarUnidadeTeste(false);

        logar(Map.of(
                "emailOuUsuario", "admin@snackbar.com",
                "senha", "admin123",
                "unidadeId", UNIDADE_TESTE_ID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unidade inválida"));
    }

    private ResultActions logar(Map<String, String> corpo) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(corpo)));
    }

    private Claims claimsDo(String corpo) throws Exception {
        return jwtService.extrairClaims(json.readTree(corpo).path("token").asText());
    }
}
