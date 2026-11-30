package com.snackbar.orquestrador.unidade;

import static com.snackbar.kernel.unidade.Unidades.APOTEOSE_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.snackbar.chatia.application.dto.HistoricoPedidosClienteContextDTO;
import com.snackbar.chatia.application.port.out.PedidosClienteContextPort;
import com.snackbar.kernel.unidade.UnidadeContext;
import com.snackbar.orquestrador.IntegracaoBase;
import com.snackbar.pedidos.application.usecases.ConfirmarPagamentoPixUseCase;

class IsolamentoPixRelatorioIntegrationTest extends IntegracaoBase {

    @Autowired
    private ConfirmarPagamentoPixUseCase confirmarPagamentoPixUseCase;
    @Autowired
    private PedidosClienteContextPort pedidosClienteContextPort;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private String adm;
    private String lau;
    private int numeroMesa;

    @BeforeEach
    void preparar() throws Exception {
        adm = loginAdmin();
        lau = loginAdminNa(LAUREANO_ID);
        abrirSessao(adm);
        abrirSessao(lau);
    }

    @Test
    void pixDaLaureanoPorWebhookFicaNaLaureano() throws Exception {
        String txid = pedidoPixNaLaureano("corr-2c-1");
        mvc.perform(post("/api/v1/webhooks/stone/pix").contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("txid", "txid-inexistente-2c", "endToEndId", "E2E-2C-0"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ignorado"));
        assertThat(jdbc.queryForObject("SELECT status FROM pagamentos WHERE correlation_id = ?", String.class, "corr-2c-1"))
                .isEqualTo("AGUARDANDO_PIX");

        mvc.perform(post("/api/v1/webhooks/stone/pix").contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("txid", txid, "endToEndId", "E2E-2C-1"))))
                .andExpect(status().is2xxSuccessful());
        verificarPagamento("corr-2c-1");
        String pendenteId = json.readTree(fila(lau, 1).andReturn().getResponse().getContentAsString())
                .get(0).path("id").asText();
        assertThat(pendenteId).isNotBlank();
        fila(adm, 0);

        String url = "/api/pedidos/fila-mesa/" + pendenteId + "/aceitar";
        String usuarioId = adminUsuarioId();
        mvc.perform(post(url).header("Authorization", "Bearer " + adm).header("X-Usuario-Id", usuarioId))
                .andExpect(status().is4xxClientError());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pedidos", Integer.class)).isZero();
        mvc.perform(post(url).header("Authorization", "Bearer " + lau).header("X-Usuario-Id", usuarioId))
                .andExpect(status().is2xxSuccessful());
        assertThat(jdbc.queryForList("SELECT unidade_id FROM pedidos", String.class)).containsExactly(LAUREANO_ID);
    }

    @Test
    void pixDaLaureanoPeloJobFicaNaLaureano() throws Exception {
        String txid = pedidoPixNaLaureano("corr-2c-2");
        UnidadeContext.executarComoRaiz(() -> confirmarPagamentoPixUseCase.executar(txid, "E2E-2C-2"));
        verificarPagamento("corr-2c-2");
        fila(lau, 1);
        fila(adm, 0);
    }

    @Test
    void relatorioDasDuasLojasPorClienteETodas() throws Exception {
        String carla = criarCliente(adm, "Carla", "11999990004");
        criarPedidoFinalizado(adm, carla, criarProduto(adm, "Cat R", "Prod R", new BigDecimal("25.00")), new BigDecimal("25.00"));
        criarPedidoFinalizado(lau, carla, criarProduto(lau, "Cat R", "Prod R", new BigDecimal("40.00")), new BigDecimal("40.00"));
        String periodo = "granularidade=DIA&dataReferencia=" + LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        String url = "/api/relatorios/vendas/clientes?" + periodo;
        consultar(url, lau).andExpect(jsonPath("$[0].valorTotal").value(40.0)).andExpect(jsonPath("$[0].quantidadePedidos").value(1));
        consultar(url, adm).andExpect(jsonPath("$[0].valorTotal").value(25.0)).andExpect(jsonPath("$[0].quantidadePedidos").value(1));
        consultar(url + "&unidade=todas", adm)
                .andExpect(jsonPath("$[0].valorTotal").value(65.0)).andExpect(jsonPath("$[0].quantidadePedidos").value(2))
                .andExpect(jsonPath("$[0].porUnidade.length()").value(2))
                .andExpect(jsonPath("$[0].porUnidade[0].unidadeId").value(APOTEOSE_ID))
                .andExpect(jsonPath("$[0].porUnidade[0].unidadeNome").value("Praça da Apoteose"))
                .andExpect(jsonPath("$[0].porUnidade[0].quantidadePedidos").value(1))
                .andExpect(jsonPath("$[0].porUnidade[0].valorTotal").value(25.0))
                .andExpect(jsonPath("$[0].porUnidade[1].unidadeId").value(LAUREANO_ID))
                .andExpect(jsonPath("$[0].porUnidade[1].unidadeNome").value("Praça da Laureano"))
                .andExpect(jsonPath("$[0].porUnidade[1].quantidadePedidos").value(1))
                .andExpect(jsonPath("$[0].porUnidade[1].valorTotal").value(40.0));
        consultar("/api/relatorios/vendas/indicadores?" + periodo + "&unidade=todas", adm)
                .andExpect(jsonPath("$.totalFaturamento").value(65.0)).andExpect(jsonPath("$.totalPedidos").value(2));
    }

    @Test
    void historicoDoClienteFicaNaLoja() throws Exception {
        String carla = criarCliente(adm, "Carla", "11999990005");
        String pApo = criarProduto(adm, "Lanches", "X-Hist-Apo", new BigDecimal("25.00"));
        String pLau = criarProduto(lau, "Lanches", "X-Hist-Lau", new BigDecimal("40.00"));
        criarPedidoFinalizado(adm, carla, pApo, new BigDecimal("25.00"));
        criarPedidoFinalizado(lau, carla, pLau, new BigDecimal("40.00"));
        MesaCriada mApo = criarMesa(adm, 1);
        MesaCriada mLau = criarMesa(lau, 1);
        verificarMaisPedidos(mLau, carla, pLau, pApo);
        verificarMaisPedidos(mApo, carla, pApo, pLau);
        verificarHistorico(LAUREANO_ID, carla, "40.00", "X-Hist-Lau", "X-Hist-Apo");
        verificarHistorico(APOTEOSE_ID, carla, "25.00", "X-Hist-Apo", "X-Hist-Lau");
    }

    private String pedidoPixNaLaureano(String correlationId) throws Exception {
        mvc.perform(put("/api/admin/pagamentos/config").header("Authorization", "Bearer " + lau)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "pixTotemAtivo", false, "cartaoTotemAtivo", false, "pixMesaAtivo", true,
                        "cartaoMesaAtivo", false, "modoMesa", "PRE_PAGO"))))
                .andExpect(status().is2xxSuccessful());
        String produto = criarProduto(lau, "Cat PIX 2C", "Prod PIX 2C", new BigDecimal("20.00"));
        MesaCriada mesa = criarMesa(lau, ++numeroMesa);
        String cliente = criarCliente(lau, "Carla", "21999990000");
        String resposta = mvc.perform(post("/api/public/mesa/pedido/pix")
                .header("X-Unidade", LAUREANO_ID).header("X-Correlation-Id", correlationId)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "mesaToken", mesa.token(), "clienteId", cliente, "nomeCliente", "Carla",
                        "itens", List.of(Map.of("produtoId", produto, "quantidade", 1))))))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        String txid = json.readTree(resposta).path("pagamento").path("txid").asText();
        assertThat(txid).isNotBlank();
        return txid;
    }

    private void verificarPagamento(String correlationId) {
        Map<String, Object> pagamento = jdbc.queryForMap("SELECT status, unidade_id FROM pagamentos WHERE correlation_id = ?", correlationId);
        assertThat(pagamento.get("status")).isEqualTo("APROVADO");
        assertThat(pagamento.get("unidade_id")).isEqualTo(LAUREANO_ID);
    }

    private ResultActions fila(String token, int quantidade) throws Exception {
        return mvc.perform(get("/api/pedidos/fila-mesa").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(quantidade));
    }

    private ResultActions consultar(String url, String token) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    private void verificarMaisPedidos(MesaCriada mesa, String cliente, String presente, String ausente) throws Exception {
        mvc.perform(get("/api/public/mesa/" + mesa.token() + "/produtos/mais-pedidos-cliente/" + cliente).param("limite", "8"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", hasItem(presente)))
                .andExpect(jsonPath("$[*].id", not(hasItem(ausente))));
    }

    private void verificarHistorico(String unidade, String cliente, String valor, String presente, String ausente) {
        HistoricoPedidosClienteContextDTO historico = UnidadeContext.executarComo(unidade, () -> {
            TransactionTemplate transacao = new TransactionTemplate(transactionManager);
            transacao.setReadOnly(true);
            // Imita a sessão que o open-in-view abre na requisição do chat.
            return transacao.execute(status -> pedidosClienteContextPort.buscarHistoricoPedidosCliente(cliente));
        });
        assertThat(historico.totalPedidos()).isEqualTo(1);
        assertThat(historico.valorTotalGasto()).isEqualByComparingTo(valor);
        assertThat(historico.produtosFavoritos()).extracting(HistoricoPedidosClienteContextDTO.ProdutoFavoritoDTO::nomeProduto)
                .contains(presente).doesNotContain(ausente);
    }
}
