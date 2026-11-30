package com.snackbar.orquestrador.caracterizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.snackbar.orquestrador.IntegracaoBase;

/**
 * Fixa o comportamento atual de balcão, sessão e caixa. As asserções não mudam
 * nas fases seguintes.
 */
class FluxoBalcaoIntegrationTest extends IntegracaoBase {

    private static final String MENSAGEM_SEM_SESSAO =
            "Nenhuma sessão de trabalho aberta. Abra a sessão antes de lançar pedidos.";

    @Test
    void pedidoBalcaoComSessaoAberta() throws Exception {
        String token = loginAdmin();
        String sessaoId = abrirSessao(token);
        String produtoId = criarProduto(token, "Lanches", "X-Burguer", new BigDecimal("25.00"));
        String clienteId = criarClienteBalcao(token);

        MvcResult resultado = mvc.perform(post("/api/pedidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content(corpoPedido(clienteId, produtoId)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        JsonNode pedido = json.readTree(resultado.getResponse().getContentAsString());
        assertThat(pedido.path("status").asText()).isEqualTo("PENDENTE");
        assertDinheiro(pedido, "valorTotal", "50.00");
        assertThat(pedido.path("sessaoId").asText()).isEqualTo(sessaoId);

        Integer quantidade = jdbc.queryForObject(
                "SELECT COUNT(*) FROM pedidos WHERE sessao_id = ?", Integer.class, sessaoId);
        assertThat(quantidade).isEqualTo(1);
    }

    @Test
    void pedidoBalcaoSemSessaoFalha() throws Exception {
        String token = loginAdmin();
        String produtoId = criarProduto(token, "Lanches", "X-Burguer", new BigDecimal("25.00"));
        String clienteId = criarClienteBalcao(token);

        MvcResult resultado = mvc.perform(post("/api/pedidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content(corpoPedido(clienteId, produtoId)))
                .andExpect(status().isUnprocessableEntity())
                .andReturn();

        JsonNode erro = json.readTree(resultado.getResponse().getContentAsString());
        assertThat(erro.path("status").asInt()).isEqualTo(422);
        assertThat(erro.path("message").asText()).isEqualTo(MENSAGEM_SEM_SESSAO);
    }

    @Test
    void sangriaEntraNoResumoDoCaixa() throws Exception {
        String token = loginAdmin();
        String sessaoId = abrirSessao(token);
        String produtoId = criarProduto(token, "Lanches", "X-Burguer", new BigDecimal("25.00"));
        String clienteId = criarClienteBalcao(token);

        mvc.perform(post("/api/pedidos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content(corpoPedido(clienteId, produtoId)))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(post("/api/caixa/sessao/" + sessaoId + "/sangria")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "valor", new BigDecimal("20.00"),
                        "descricao", "Troco"))))
                .andExpect(status().is2xxSuccessful());

        MvcResult resultado = mvc.perform(get("/api/caixa/sessao/" + sessaoId + "/resumo")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode resumo = json.readTree(resultado.getResponse().getContentAsString());
        assertDinheiro(resumo, "valorAbertura", "100.00");
        assertDinheiro(resumo, "totalVendasDinheiro", "50.00");
        assertDinheiro(resumo, "totalSangrias", "20.00");
        assertDinheiro(resumo, "saldoEsperado", "130.00");
    }

    @Test
    void finalizarSessaoFechaOCaixa() throws Exception {
        String token = loginAdmin();
        String sessaoId = abrirSessao(token);

        mvc.perform(put("/api/sessoes-trabalho/" + sessaoId + "/finalizar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "valorFechamento", new BigDecimal("130.00")))))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get("/api/sessoes-trabalho/ativa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    private String criarClienteBalcao(String token) throws Exception {
        MvcResult resultado = mvc.perform(post("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "nome", "Balcão",
                        "telefone", "11900000001"))))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(resultado.getResponse().getContentAsString()).path("id").asText();
    }

    private String corpoPedido(String clienteId, String produtoId) throws Exception {
        return json.writeValueAsString(Map.of(
                "clienteId", clienteId,
                "clienteNome", "Balcão",
                "itens", List.of(Map.of(
                        "produtoId", produtoId,
                        "quantidade", 2)),
                "meiosPagamento", List.of(Map.of(
                        "meioPagamento", "DINHEIRO",
                        "valor", new BigDecimal("50.00"))),
                "usuarioId", adminUsuarioId()));
    }

    private static void assertDinheiro(JsonNode corpo, String campo, String esperado) {
        JsonNode valor = corpo.get(campo);
        assertThat(valor).as("campo %s em %s", campo, corpo).isNotNull();
        assertThat(valor.decimalValue()).as(campo).isEqualByComparingTo(esperado);
    }
}
