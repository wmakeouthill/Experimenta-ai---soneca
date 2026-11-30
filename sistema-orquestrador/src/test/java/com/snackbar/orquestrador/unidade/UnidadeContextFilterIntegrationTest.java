package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.snackbar.autenticacao.infrastructure.config.JwtProperties;
import com.snackbar.kernel.unidade.UnidadeContext;
import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Import(UnidadeContextFilterIntegrationTest.EcoUnidadeController.class)
class UnidadeContextFilterIntegrationTest extends IntegracaoBase {

    private static final String HEADER_UNIDADE = "X-Unidade";
    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");

    @Autowired
    private JwtProperties jwtProperties;

    @Test
    void webhookRodaEmModoRaiz() throws Exception {
        assertEquals(UnidadeContext.RAIZ, eco(get("/api/v1/webhooks/getnet/eco-unidade")));
    }

    @Test
    void staffUsaAUnidadeDoTokenEIgnoraOHeader() throws Exception {
        criarUnidadeTeste(true);
        String token = loginAdminNa(UNIDADE_TESTE_ID);

        assertEquals(UNIDADE_TESTE_ID, eco(get("/api/pedidos/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(HEADER_UNIDADE, Unidades.APOTEOSE_ID)));

        criarProduto(token, "Cat 1C", "Prod 1C", new BigDecimal("10.00"));
        assertEquals(UNIDADE_TESTE_ID, jdbc.queryForObject(
                "SELECT unidade_id FROM categorias WHERE nome = ?", String.class, "Cat 1C"));
    }

    @Test
    void unidadeDesativadaComTokenValidoDa401() throws Exception {
        criarUnidadeTeste(true);
        String token = loginAdminNa(UNIDADE_TESTE_ID);
        jdbc.update("UPDATE unidades SET ativa = FALSE WHERE id = ?", UNIDADE_TESTE_ID);

        mvc.perform(get("/api/pedidos/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(status().reason("Unidade inativa"));
    }

    @Test
    void tokenAntigoSemClaimEntraNaPadrao() throws Exception {
        String token = Jwts.builder()
                .subject("admin@snackbar.com")
                .claim("id", adminUsuarioId())
                .claim("nome", "Admin")
                .claim("role", "ROLE_ADMINISTRADOR")
                .expiration(Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))
                .signWith(Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertEquals(Unidades.APOTEOSE_ID, eco(get("/api/pedidos/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)));
    }

    @Test
    void tokenDaMesaNoCaminhoDecideAUnidade() throws Exception {
        criarUnidadeTeste(true);
        MesaCriada mesa = criarMesa(loginAdminNa(UNIDADE_TESTE_ID), 1);

        assertEquals(UNIDADE_TESTE_ID, eco(get("/api/public/mesa/" + mesa.token() + "/eco-unidade")
                .header(HEADER_UNIDADE, Unidades.APOTEOSE_ID)));
        assertEquals(Unidades.APOTEOSE_ID, eco(get("/api/public/mesa/nao-existe/eco-unidade")));
        mvc.perform(get("/api/public/mesa/nao-existe")).andExpect(status().isNotFound());
    }

    @Test
    void rotaPublicaSemTokenNoCaminhoUsaOHeader() throws Exception {
        criarUnidadeTeste(true);

        assertEquals(UNIDADE_TESTE_ID, eco(get("/api/public/status-loja/eco-unidade")
                .header(HEADER_UNIDADE, UNIDADE_TESTE_ID)));
        assertEquals(Unidades.APOTEOSE_ID, eco(get("/api/public/status-loja/eco-unidade")));
        assertEquals(UNIDADE_TESTE_ID, eco(get("/api/public/mesa/pedido/eco-unidade")
                .header(HEADER_UNIDADE, UNIDADE_TESTE_ID)));
    }

    @Test
    void headerInexistenteOuInativoDa400() throws Exception {
        mvc.perform(get("/api/public/status-loja/eco-unidade").header(HEADER_UNIDADE, "nao-existe"))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason("Unidade inválida"));

        criarUnidadeTeste(false);

        mvc.perform(get("/api/public/status-loja/eco-unidade").header(HEADER_UNIDADE, UNIDADE_TESTE_ID))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason("Unidade inválida"));
    }

    @Test
    void relatorioAceitaUnidadeETodasSoParaAdmin() throws Exception {
        criarUnidadeTeste(true);
        String admin = loginAdmin();
        String hoje = LocalDate.now(ZONA).toString();

        assertEquals(UnidadeContext.RAIZ, eco(get("/api/relatorios/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .param("unidade", "todas")));
        assertEquals(UNIDADE_TESTE_ID, eco(get("/api/relatorios/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .param("unidade", UNIDADE_TESTE_ID)));
        assertEquals(Unidades.APOTEOSE_ID, eco(get("/api/relatorios/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)));
        mvc.perform(get("/api/relatorios/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .param("unidade", "nao-existe"))
                .andExpect(status().isBadRequest())
                .andExpect(status().reason("Unidade inválida"));
        mvc.perform(get("/api/pedidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .param("dataInicioSessao", hoje)
                .param("unidade", "todas"))
                .andExpect(status().isOk());

        criarUsuario(admin, "Operador 1C", "operador-1c3@snackbar.com", "operador1", "OPERADOR");
        String operador = login("operador-1c3@snackbar.com", "operador1");

        mvc.perform(get("/api/relatorios/eco-unidade")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + operador)
                .param("unidade", "todas"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/pedidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + operador)
                .param("dataInicioSessao", hoje)
                .param("unidade", "todas"))
                .andExpect(status().isForbidden());
    }

    private String eco(MockHttpServletRequestBuilder requisicao) throws Exception {
        MvcResult resultado = mvc.perform(requisicao).andExpect(status().isOk()).andReturn();
        return resultado.getResponse().getContentAsString();
    }

    @RestController
    static class EcoUnidadeController {

        @GetMapping(path = {
                "/api/v1/webhooks/getnet/eco-unidade",
                "/api/public/mesa/{token}/eco-unidade",
                "/api/public/mesa/pedido/eco-unidade",
                "/api/public/status-loja/eco-unidade",
                "/api/pedidos/eco-unidade",
                "/api/relatorios/eco-unidade"
        }, produces = MediaType.TEXT_PLAIN_VALUE)
        String eco() {
            return UnidadeContext.atual();
        }
    }
}
