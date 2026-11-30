package com.snackbar.orquestrador.caracterizacao;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.snackbar.orquestrador.IntegracaoBase;
import com.snackbar.pedidos.infrastructure.jobs.MonitorPagamentosPixJob;

class FluxoPagamentoRelatorioIntegrationTest extends IntegracaoBase {

    @Autowired
    private MonitorPagamentosPixJob monitorPagamentosPixJob;

    private String token;
    private String configuracaoOriginal;

    @BeforeEach
    void guardarConfiguracao() throws Exception {
        token = loginAdmin();
        configuracaoOriginal = mvc.perform(get("/api/admin/pagamentos/config")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @AfterEach
    void restaurarConfiguracao() throws Exception {
        if (configuracaoOriginal != null) {
            mvc.perform(put("/api/admin/pagamentos/config")
                    .header("Authorization", "Bearer " + token)
                    .contentType(APPLICATION_JSON).content(configuracaoOriginal))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void pixMesaConfirmadoPorWebhookLiberaPedido() throws Exception {
        JsonNode resposta = criarPedidoPix();
        String pedidoId = resposta.path("pedido").path("id").asText();
        String txid = resposta.path("pagamento").path("txid").asText();
        assertFalse(pedidoId.isBlank());
        assertFalse(txid.isBlank());
        assertEquals("AGUARDANDO_PIX", pagamento().path("status").asText());
        assertFalse(fila().toString().contains(pedidoId));

        mvc.perform(post("/api/v1/webhooks/stone/pix").contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("txid", txid, "endToEndId", "E2E-TESTE-1"))))
                .andExpect(status().is2xxSuccessful());

        assertEquals("APROVADO", pagamento().path("status").asText());
        assertTrue(fila().toString().contains(pedidoId));
    }

    @Test
    void jobPixRodaForaDeRequisicao() throws Exception {
        criarPedidoPix();
        assertDoesNotThrow(() -> monitorPagamentosPixJob.executar());
        assertEquals("AGUARDANDO_PIX", pagamento().path("status").asText());
    }

    @Test
    void relatoriosVeemClienteEVendas() throws Exception {
        String clienteId = resposta(post("/api/clientes"), Map.of("nome", "Carla", "telefone", "21999990000"), 201)
                .path("id").asText();
        abrirSessao(token);
        String produtoId = criarProduto(token, "Lanches", "Lanche", new BigDecimal("25.00"));
        String pedidoId = resposta(post("/api/pedidos"), Map.of(
                "clienteId", clienteId, "clienteNome", "Carla", "usuarioId", adminUsuarioId(),
                "itens", List.of(Map.of("produtoId", produtoId, "quantidade", 1)),
                "meiosPagamento", List.of(Map.of("meioPagamento", "DINHEIRO", "valor", new BigDecimal("25.00")))), 201)
                .path("id").asText();
        resposta(put("/api/pedidos/" + pedidoId + "/status"), Map.of("status", "FINALIZADO"), 200);

        JsonNode indicadores = relatorio("indicadores");
        assertEquals(25.0, indicadores.path("totalFaturamento").asDouble());
        assertEquals(1, indicadores.path("totalPedidos").asLong());
        assertEquals(25.0, indicadores.path("ticketMedio").asDouble());
        assertEquals(100.0, indicadores.path("crescimentoPercentual").asDouble());
        JsonNode clientes = relatorio("clientes");
        assertEquals(1, clientes.size());
        assertEquals("Carla", clientes.get(0).path("clienteNome").asText());
        assertEquals(25.0, clientes.get(0).path("valorTotal").asDouble());
        assertEquals(1, clientes.get(0).path("quantidadePedidos").asLong());
    }

    private JsonNode criarPedidoPix() throws Exception {
        resposta(put("/api/admin/pagamentos/config"), Map.of(
                "pixTotemAtivo", false, "cartaoTotemAtivo", false, "pixMesaAtivo", true,
                "cartaoMesaAtivo", false, "modoMesa", "PRE_PAGO"), 200);
        abrirSessao(token);
        String produtoId = criarProduto(token, "Lanches", "Lanche", new BigDecimal("25.00"));
        MesaCriada mesa = criarMesa(token, 1);
        String clienteId = resposta(post("/api/clientes"), Map.of("nome", "Carla", "telefone", "21999990000"), 201)
                .path("id").asText();
        return resposta(post("/api/public/mesa/pedido/pix").header("X-Correlation-Id", "corr-teste-1"), Map.of(
                "mesaToken", mesa.token(), "clienteId", clienteId, "nomeCliente", "Carla",
                "itens", List.of(Map.of("produtoId", produtoId, "quantidade", 1))), 201);
    }

    private JsonNode pagamento() throws Exception {
        return resposta(get("/api/v1/pagamentos/corr-teste-1"), null, 200);
    }

    private JsonNode fila() throws Exception {
        return resposta(get("/api/pedidos/fila-mesa"), null, 200);
    }

    private JsonNode relatorio(String nome) throws Exception {
        return resposta(get("/api/relatorios/vendas/" + nome)
                .param("granularidade", "DIA")
                .param("dataReferencia", LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString()), null, 200);
    }

    private JsonNode resposta(MockHttpServletRequestBuilder requisicao, Object corpo, int statusEsperado) throws Exception {
        requisicao.header("Authorization", "Bearer " + token);
        if (corpo != null) {
            requisicao.contentType(APPLICATION_JSON).content(json.writeValueAsString(corpo));
        }
        String conteudo = mvc.perform(requisicao).andExpect(status().is(statusEsperado))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(conteudo);
    }
}
