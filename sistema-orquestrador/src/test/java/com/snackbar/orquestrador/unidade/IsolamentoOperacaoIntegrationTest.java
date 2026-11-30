package com.snackbar.orquestrador.unidade;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

class IsolamentoOperacaoIntegrationTest extends IntegracaoBase {

    private static final String HEADER_UNIDADE = "X-Unidade";

    private String adm;
    private String lau;

    @BeforeEach
    void preparar() throws Exception {
        adm = loginAdmin();
        lau = loginAdminNa(LAUREANO_ID);
    }

    @Test
    void sessoesDasDuasLojasAbertasAoMesmoTempo() throws Exception {
        String sApo = abrirSessao(adm);

        mvc.perform(get("/api/sessoes-trabalho/ativa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isNotFound());

        String sLau = abrirSessao(lau);

        mvc.perform(get("/api/sessoes-trabalho/ativa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sApo))
                .andExpect(jsonPath("$.numeroSessao").value(1));

        mvc.perform(get("/api/sessoes-trabalho/ativa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sLau))
                .andExpect(jsonPath("$.numeroSessao").value(1));
    }

    @Test
    void pedidoDeUmaLojaNaoApareceNaOutra() throws Exception {
        String sApo = abrirSessao(adm);
        String sLau = abrirSessao(lau);
        String pApo = criarProduto(adm, "Lanches", "X-Apo", new BigDecimal("25.00"));
        String pLau = criarProduto(lau, "Lanches", "X-Lau", new BigDecimal("30.00"));
        MesaCriada mLau = criarMesa(lau, 1);
        String emailTotem = "totem-lau-" + UUID.randomUUID() + "@teste.com";
        criarUsuario(adm, "Totem Lau", emailTotem, "totem123", "TOTEM");
        String totLau = loginNa(emailTotem, "totem123", LAUREANO_ID);
        String clienteBalcao = criarCliente(adm, "Balcão", "11900000001");
        String clienteMesa = criarCliente(lau, "Ana", "11988880001");

        String idApo = idCriado(mvc.perform(post("/api/pedidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm)
                .contentType(APPLICATION_JSON)
                .content(corpoPedidoBalcao(clienteBalcao, pApo, new BigDecimal("50.00"))))
                .andExpect(status().is2xxSuccessful())
                .andReturn());
        String idLau = idCriado(mvc.perform(post("/api/pedidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(corpoPedidoBalcao(clienteBalcao, pLau, new BigDecimal("60.00"))))
                .andExpect(status().is2xxSuccessful())
                .andReturn());

        mvc.perform(post("/api/public/mesa/pedido")
                .header(HEADER_UNIDADE, LAUREANO_ID)
                .contentType(APPLICATION_JSON)
                .content(corpoPedidoMesa(mLau.token(), clienteMesa, pLau)))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(post("/api/autoatendimento/pedido")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + totLau)
                .contentType(APPLICATION_JSON)
                .content(corpoPedidoTotem(pLau, new BigDecimal("30.00"))))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get("/api/pedidos").param("sessaoId", sApo)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(idApo));
        mvc.perform(get("/api/pedidos").param("sessaoId", sLau)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/pedidos/fila-mesa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/pedidos/fila-totem")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/pedidos/" + idLau)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/pedidos").param("sessaoId", sLau)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(idLau));
        mvc.perform(get("/api/pedidos/fila-mesa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/pedidos/fila-totem")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/pedidos/" + idApo)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isNotFound());
    }

    @Test
    void pedidoDeMesaComHeaderDeOutraLojaDa404() throws Exception {
        abrirSessao(adm);
        abrirSessao(lau);
        String pLau = criarProduto(lau, "Lanches", "X-Lau", new BigDecimal("30.00"));
        MesaCriada mLau = criarMesa(lau, 1);
        String clienteMesa = criarCliente(lau, "Ana", "11988880001");
        String corpo = corpoPedidoMesa(mLau.token(), clienteMesa, pLau);

        mvc.perform(post("/api/public/mesa/pedido")
                .header(HEADER_UNIDADE, Unidades.APOTEOSE_ID)
                .contentType(APPLICATION_JSON)
                .content(corpo))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/public/mesa/pedido")
                .contentType(APPLICATION_JSON)
                .content(corpo))
                .andExpect(status().isNotFound());

        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM pedidos_pendentes_mesa", Integer.class));
    }

    @Test
    void mesaUmNasDuasLojas() throws Exception {
        MesaCriada mApo = criarMesa(adm, 1);
        MesaCriada mLau = criarMesa(lau, 1);

        assertNotEquals(mApo.token(), mLau.token());
        assertEquals(2, jdbc.queryForObject(
                "SELECT COUNT(*) FROM mesas WHERE numero = 1", Integer.class));
    }

    @Test
    void fecharLaureanoNaoFechaApoteose() throws Exception {
        String sApo = abrirSessao(adm);
        String sLau = abrirSessao(lau);

        MvcResult a = mvc.perform(get("/api/public/status-loja/stream"))
                .andExpect(request().asyncStarted())
                .andReturn();
        MvcResult b = mvc.perform(get("/api/public/status-loja/stream").param("unidade", LAUREANO_ID))
                .andExpect(request().asyncStarted())
                .andReturn();

        mvc.perform(put("/api/sessoes-trabalho/" + sLau + "/finalizar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "valorFechamento", new BigDecimal("100.00")))))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get("/api/public/status-loja"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ABERTA"));
        mvc.perform(get("/api/public/status-loja")
                .header(HEADER_UNIDADE, LAUREANO_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FECHADA"));
        mvc.perform(get("/api/sessoes-trabalho/ativa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sApo));

        String conteudoA = a.getResponse().getContentAsString();
        String conteudoB = b.getResponse().getContentAsString();
        assertTrue(conteudoB.contains("FECHADA"), conteudoB);
        assertFalse(conteudoA.contains("FECHADA"), conteudoA);
    }

    @Test
    void caixaDeCadaLojaSoVeOProprio() throws Exception {
        String sApo = abrirSessao(adm);
        String sLau = abrirSessao(lau);

        mvc.perform(post("/api/caixa/sessao/" + sApo + "/sangria")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "valor", new BigDecimal("10.00"),
                        "descricao", "Sangria Apo"))))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(post("/api/caixa/sessao/" + sLau + "/sangria")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "valor", new BigDecimal("20.00"),
                        "descricao", "Sangria Lau"))))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get("/api/caixa/sessao/" + sApo + "/movimentacoes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].descricao", hasItem("Sangria Apo")))
                .andExpect(jsonPath("$[*].descricao", not(hasItem("Sangria Lau"))));
        mvc.perform(get("/api/caixa/sessao/" + sLau + "/movimentacoes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].descricao", hasItem("Sangria Lau")))
                .andExpect(jsonPath("$[*].descricao", not(hasItem("Sangria Apo"))));
        mvc.perform(get("/api/caixa/sessao/" + sLau + "/movimentacoes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(post("/api/caixa/sessao/" + sLau + "/sangria")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "valor", new BigDecimal("10.00"),
                        "descricao", "Sangria Apo"))))
                .andExpect(status().isNotFound());

        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM movimentacoes_caixa WHERE sessao_id = ?",
                Integer.class, sLau));
    }

    private String corpoPedidoBalcao(String clienteId, String produtoId, BigDecimal valor) throws Exception {
        return json.writeValueAsString(Map.of(
                "clienteId", clienteId,
                "clienteNome", "Balcão",
                "itens", List.of(Map.of(
                        "produtoId", produtoId,
                        "quantidade", 2)),
                "meiosPagamento", List.of(Map.of(
                        "meioPagamento", "DINHEIRO",
                        "valor", valor)),
                "usuarioId", adminUsuarioId()));
    }

    private String corpoPedidoMesa(String mesaToken, String clienteId, String produtoId) throws Exception {
        return json.writeValueAsString(Map.of(
                "mesaToken", mesaToken,
                "clienteId", clienteId,
                "nomeCliente", "Ana",
                "itens", List.of(Map.of("produtoId", produtoId, "quantidade", 1))));
    }

    private String corpoPedidoTotem(String produtoId, BigDecimal valor) throws Exception {
        return json.writeValueAsString(Map.of(
                "nomeCliente", "Bia",
                "itens", List.of(Map.of("produtoId", produtoId, "quantidade", 1)),
                "meiosPagamento", List.of(Map.of(
                        "meioPagamento", "DINHEIRO",
                        "valor", valor)),
                "piso", "TERREO"));
    }

    private String idCriado(MvcResult resultado) throws Exception {
        String id = json.readTree(resultado.getResponse().getContentAsString()).path("id").asText();
        if (id.isBlank()) {
            throw new IllegalStateException("Resposta sem id");
        }
        return id;
    }
}
