package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import com.snackbar.orquestrador.IntegracaoBase;
import com.snackbar.pedidos.infrastructure.jobs.MonitorPagamentosPixJob;

class PagamentoModoRaizIntegrationTest extends IntegracaoBase {

    @Autowired
    private MonitorPagamentosPixJob monitorPagamentosPixJob;

    @Test
    void jobExpiraPixDeOutraUnidade() throws Exception {
        criarUnidadeTeste(true);
        String t = loginAdminNa(UNIDADE_TESTE_ID);

        mvc.perform(put("/api/admin/pagamentos/config")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + t)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "pixTotemAtivo", false,
                        "cartaoTotemAtivo", false,
                        "pixMesaAtivo", true,
                        "cartaoMesaAtivo", false,
                        "modoMesa", "PRE_PAGO"))))
                .andExpect(status().is2xxSuccessful());

        abrirSessao(t);
        String produto = criarProduto(t, "Cat PIX 1D", "Prod PIX 1D", new BigDecimal("20.00"));
        MesaCriada mesa = criarMesa(t, 1);
        String clienteId = json.readTree(mvc.perform(post("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + t)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("nome", "Carla", "telefone", "21999990000"))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString())
                .path("id").asText();

        mvc.perform(post("/api/public/mesa/pedido/pix")
                .header("X-Unidade", UNIDADE_TESTE_ID)
                .header("X-Correlation-Id", "corr-1d-1")
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "mesaToken", mesa.token(),
                        "clienteId", clienteId,
                        "nomeCliente", "Carla",
                        "itens", List.of(Map.of("produtoId", produto, "quantidade", 1))))))
                .andExpect(status().is2xxSuccessful());

        jdbc.update(
                "UPDATE pagamentos SET pix_expiracao_em = '2020-01-01 00:00:00' WHERE correlation_id = 'corr-1d-1'");

        monitorPagamentosPixJob.executar();

        assertEquals("EXPIRADO", jdbc.queryForObject(
                "SELECT status FROM pagamentos WHERE correlation_id = 'corr-1d-1'",
                String.class));
    }
}
