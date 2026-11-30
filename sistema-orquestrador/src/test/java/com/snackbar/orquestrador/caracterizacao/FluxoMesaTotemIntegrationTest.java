package com.snackbar.orquestrador.caracterizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.fasterxml.jackson.databind.JsonNode;
import com.snackbar.orquestrador.IntegracaoBase;

/**
 * Caracterização do fluxo atual de mesa, totem e status da loja.
 * Os valores abaixo são os que a API devolve hoje.
 */
class FluxoMesaTotemIntegrationTest extends IntegracaoBase {

    private static final String MENSAGEM_LOJA_RECUSA =
            "A loja não está recebendo pedidos no momento. Tente novamente em instantes.";
    private static final String MENSAGEM_FECHADA = "Estamos fechados no momento. Volte em breve!";
    private static final String MENSAGEM_PAUSADA =
            "Estamos temporariamente indisponíveis. Voltamos em breve!";

    @Test
    void pedidoMesaEntraNaFilaEViraPedidoAoAceitar() throws Exception {
        String token = loginAdmin();
        abrirSessao(token);
        String produtoId = criarProduto(token, "Lanches", "Coxinha", new BigDecimal("10.00"));
        MesaCriada mesa = criarMesa(token, 1);
        String clienteId = criarCliente(token, "Ana", "11988880001");

        JsonNode cardapio = ler(mvc.perform(get("/api/public/mesa/" + mesa.token() + "/cardapio"))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(textos(cardapio.path("produtos"), "id")).contains(produtoId);
        assertThat(textos(cardapio.path("produtos"), "nome")).contains("Coxinha");

        JsonNode criado = ler(mvc.perform(post("/api/public/mesa/pedido")
                .contentType(APPLICATION_JSON)
                .content(corpoPedidoMesa(mesa.token(), clienteId, "Ana", produtoId)))
                .andExpect(status().isCreated())
                .andReturn());
        String pendenteId = criado.path("id").asText();

        JsonNode fila = ler(mvc.perform(get("/api/pedidos/fila-mesa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(textos(fila, "id")).contains(pendenteId);
        assertThat(textos(fila, "nomeCliente")).contains("Ana");

        mvc.perform(post("/api/pedidos/fila-mesa/" + pendenteId + "/aceitar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-Usuario-Id", adminUsuarioId()))
                .andExpect(status().isOk());

        JsonNode filaDepois = ler(mvc.perform(get("/api/pedidos/fila-mesa")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(textos(filaDepois, "id")).doesNotContain(pendenteId);
        assertThat(contar("pedidos")).isEqualTo(1);
    }

    @Test
    void lojaPausadaRecusaPedidoMesa() throws Exception {
        String token = loginAdmin();
        String sessaoId = abrirSessao(token);
        String produtoId = criarProduto(token, "Lanches", "Coxinha", new BigDecimal("10.00"));
        MesaCriada mesa = criarMesa(token, 1);
        String clienteId = criarCliente(token, "Ana", "11988880001");

        mvc.perform(put("/api/sessoes-trabalho/" + sessaoId + "/pausar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(post("/api/public/mesa/pedido")
                .contentType(APPLICATION_JSON)
                .content(corpoPedidoMesa(mesa.token(), clienteId, "Ana", produtoId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value(MENSAGEM_LOJA_RECUSA));

        assertThat(contar("pedidos")).isZero();
        assertThat(contar("pedidos_pendentes_mesa")).isZero();
    }

    @Test
    void totemCriaPedidoEAdminAceita() throws Exception {
        String admin = loginAdmin();
        abrirSessao(admin);
        String produtoId = criarProduto(admin, "Bebidas", "Suco", new BigDecimal("25.00"));
        criarUsuario(admin, "Totem Teste", "totem@teste.com", "totem123", "TOTEM");
        String totem = login("totem@teste.com", "totem123");

        mvc.perform(post("/api/autoatendimento/pedido")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + totem)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "nomeCliente", "Bia",
                        "itens", List.of(Map.of("produtoId", produtoId, "quantidade", 1)),
                        "meiosPagamento", List.of(Map.of(
                                "meioPagamento", "DINHEIRO",
                                "valor", new BigDecimal("25.00"))),
                        "piso", "TERREO"))))
                .andExpect(status().isCreated());

        JsonNode fila = ler(mvc.perform(get("/api/pedidos/fila-totem")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(textos(fila, "nomeCliente")).contains("Bia");
        String pendenteId = idComNome(fila, "Bia");

        mvc.perform(post("/api/pedidos/fila-totem/" + pendenteId + "/aceitar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .header("X-Usuario-Id", adminUsuarioId()))
                .andExpect(status().isOk());

        assertThat(contar("pedidos")).isEqualTo(1);
    }

    @Test
    void statusLojaPublicoSegueASessao() throws Exception {
        esperarStatusLoja("FECHADA", MENSAGEM_FECHADA, null);

        String token = loginAdmin();
        String sessaoId = abrirSessao(token);
        esperarStatusLoja("ABERTA", null, 1);

        mvc.perform(put("/api/sessoes-trabalho/" + sessaoId + "/pausar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        esperarStatusLoja("PAUSADA", MENSAGEM_PAUSADA, 1);
    }

    private String criarCliente(String token, String nome, String telefone) throws Exception {
        JsonNode resposta = ler(mvc.perform(post("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("nome", nome, "telefone", telefone))))
                .andExpect(status().isCreated())
                .andReturn());
        String id = resposta.path("id").asText();
        if (id.isBlank()) {
            throw new IllegalStateException("Resposta sem id: " + resposta);
        }
        return id;
    }

    private String corpoPedidoMesa(String mesaToken, String clienteId, String nomeCliente, String produtoId)
            throws Exception {
        return json.writeValueAsString(Map.of(
                "mesaToken", mesaToken,
                "clienteId", clienteId,
                "nomeCliente", nomeCliente,
                "itens", List.of(Map.of("produtoId", produtoId, "quantidade", 1))));
    }

    private void esperarStatusLoja(String statusLoja, String mensagem, Integer numeroSessao) throws Exception {
        ResultActions resposta = mvc.perform(get("/api/public/status-loja"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(statusLoja));
        if (mensagem == null) {
            resposta.andExpect(jsonPath("$.mensagem").value(nullValue()));
        } else {
            resposta.andExpect(jsonPath("$.mensagem").value(mensagem));
        }
        if (numeroSessao == null) {
            resposta.andExpect(jsonPath("$.numeroSessao").value(nullValue()));
        } else {
            resposta.andExpect(jsonPath("$.numeroSessao").value(numeroSessao));
        }
    }

    private JsonNode ler(MvcResult resultado) throws Exception {
        String corpo = resultado.getResponse().getContentAsString();
        if (corpo.isBlank()) {
            return json.nullNode();
        }
        return json.readTree(corpo);
    }

    private static List<String> textos(JsonNode lista, String campo) {
        List<String> valores = new ArrayList<>();
        if (lista != null && lista.isArray()) {
            lista.forEach(item -> valores.add(item.path(campo).asText()));
        }
        return valores;
    }

    private static String idComNome(JsonNode lista, String nome) {
        if (lista != null && lista.isArray()) {
            for (JsonNode item : lista) {
                if (nome.equals(item.path("nomeCliente").asText())) {
                    return item.path("id").asText();
                }
            }
        }
        throw new IllegalStateException("Fila sem cliente " + nome + ": " + lista);
    }

    private long contar(String tabela) {
        Long quantidade = jdbc.queryForObject("SELECT COUNT(*) FROM `" + tabela + "`", Long.class);
        return quantidade == null ? 0 : quantidade;
    }
}
