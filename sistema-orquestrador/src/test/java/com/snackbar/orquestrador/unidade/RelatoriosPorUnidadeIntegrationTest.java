package com.snackbar.orquestrador.unidade;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import com.snackbar.orquestrador.IntegracaoBase;

class RelatoriosPorUnidadeIntegrationTest extends IntegracaoBase {
    private String adm;
    private String t;
    private String hoje;
    private String periodo;

    @BeforeEach
    void prepararVendas() throws Exception {
        criarUnidadeTeste(true);
        adm = loginAdmin();
        t = loginAdminNa(UNIDADE_TESTE_ID);
        String carla = criarCliente(adm, "Carla", "11999990002");
        abrirSessao(adm);
        criarPedidoFinalizado(adm, carla, criarProduto(adm, "Cat R", "Prod R", new BigDecimal("25.00")), new BigDecimal("25.00"));
        abrirSessao(t);
        criarPedidoFinalizado(t, carla, criarProduto(t, "Cat R", "Prod R", new BigDecimal("40.00")), new BigDecimal("40.00"));
        hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();
        periodo = "granularidade=DIA&dataReferencia=" + hoje;
    }

    @Test
    void indicadoresPorUnidadeEComTodas() throws Exception {
        String url = "/api/relatorios/vendas/indicadores?" + periodo;
        consultar(url, adm).andExpect(jsonPath("$.totalFaturamento").value(25.0)).andExpect(jsonPath("$.totalPedidos").value(1));
        consultar(url, t).andExpect(jsonPath("$.totalFaturamento").value(40.0)).andExpect(jsonPath("$.totalPedidos").value(1));
        consultar(url + "&unidade=todas", adm).andExpect(jsonPath("$.totalFaturamento").value(65.0)).andExpect(jsonPath("$.totalPedidos").value(2));
        consultar(url + "&unidade=" + UNIDADE_TESTE_ID, adm).andExpect(jsonPath("$.totalFaturamento").value(40.0));
    }

    @Test
    void clienteDasDuasUnidadesSomaNoTodas() throws Exception {
        String url = "/api/relatorios/vendas/clientes?" + periodo;
        consultar(url, adm).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].clienteNome").value("Carla"))
                .andExpect(jsonPath("$[0].valorTotal").value(25.0)).andExpect(jsonPath("$[0].quantidadePedidos").value(1));
        consultar(url + "&unidade=todas", adm).andExpect(jsonPath("$[0].valorTotal").value(65.0))
                .andExpect(jsonPath("$[0].quantidadePedidos").value(2));
    }

    @Test
    void pedidosDoDiaDoFinanceiroPorUnidade() throws Exception {
        String url = "/api/pedidos?dataInicioSessao=" + hoje;
        consultar(url, adm).andExpect(jsonPath("$.length()").value(1));
        consultar(url, t).andExpect(jsonPath("$.length()").value(1));
        consultar(url + "&unidade=todas", adm).andExpect(jsonPath("$.length()").value(2));
    }

    private ResultActions consultar(String url, String token) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }
}
