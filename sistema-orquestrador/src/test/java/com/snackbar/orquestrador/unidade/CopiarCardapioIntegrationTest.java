package com.snackbar.orquestrador.unidade;

import static com.snackbar.kernel.unidade.Unidades.APOTEOSE_ID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.snackbar.orquestrador.IntegracaoBase;

class CopiarCardapioIntegrationTest extends IntegracaoBase {
    private static final String FOTO = "data:image/png;base64,iVBORw0KGgo=";
    private String adm, t, xBurger, xSalada, bacon;

    @BeforeEach
    void preparar() throws Exception {
        criarUnidadeTeste(true);
        adm = loginAdmin();
        t = loginAdminNa(UNIDADE_TESTE_ID);
        xBurger = criarProduto(adm, "Lanches", "X-Burger", new BigDecimal("20.00"));
        xSalada = criarProduto(adm, "Lanches", "X-Salada", new BigDecimal("18.00"));
        chamar(put("/api/produtos/" + xBurger), adm, Map.of("nome", "X-Burger", "descricao", "", "preco", 20, "categoria", "Lanches", "disponivel", true, "foto", FOTO), 200);
        chamar(put("/api/produtos/" + xSalada), adm, Map.of("nome", "X-Salada", "descricao", "", "preco", 18, "categoria", "Lanches", "disponivel", false, "foto", ""), 200);
        bacon = chamar(post("/api/adicionais"), adm, Map.of("nome", "Bacon", "descricao", "", "preco", 4.00, "categoria", "Lanches"), 201).path("id").asText();
        chamar(post("/api/produtos/" + xBurger + "/adicionais/" + bacon), adm, null, 200);
        jdbc.update("INSERT INTO itens_estoque (id, nome, unidade_medida, unidade_id, created_at, updated_at) VALUES (?, 'Pão', 'UN', ?, NOW(), NOW())", UUID.randomUUID().toString(), APOTEOSE_ID);
    }

    @Test
    void copiaCardapioParaUnidadeVazia() throws Exception {
        JsonNode resultado = copiar(t, Map.of("unidadeOrigemId", APOTEOSE_ID), 201);
        assertEquals(1, resultado.path("categorias").asInt());
        assertEquals(2, resultado.path("produtos").asInt());
        assertEquals(1, resultado.path("adicionais").asInt());
        JsonNode produtos = chamar(get("/api/produtos"), t, null, 200);
        assertEquals(2, produtos.size());
        for (JsonNode produto : produtos) {
            assertFalse(Set.of(xBurger, xSalada).contains(produto.path("id").asText()));
            if (produto.path("nome").asText().equals("X-Burger")) {
                assertEquals(0, new BigDecimal("20.00").compareTo(produto.path("preco").decimalValue()));
                assertEquals(FOTO, produto.path("foto").asText());
            } else {
                assertEquals("X-Salada", produto.path("nome").asText());
                assertFalse(produto.path("disponivel").asBoolean());
            }
        }
        var ids = jdbc.queryForList("SELECT adicional_id FROM produtos_adicionais WHERE unidade_id = ?", String.class, UNIDADE_TESTE_ID);
        assertEquals(1, ids.size());
        assertNotEquals(bacon, ids.get(0));
        assertEquals(UNIDADE_TESTE_ID, jdbc.queryForObject("SELECT unidade_id FROM adicionais WHERE id = ?", String.class, ids.get(0)));
        JsonNode origem = chamar(get("/api/produtos"), adm, null, 200);
        assertEquals(2, origem.size());
        assertEquals(Set.of(xBurger, xSalada), Set.of(origem.get(0).path("id").asText(), origem.get(1).path("id").asText()));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM itens_estoque WHERE unidade_id = ?", Integer.class, UNIDADE_TESTE_ID));
    }

    @Test
    void recusaQuandoDestinoJaTemCardapio() throws Exception {
        criarProduto(t, "Bebidas", "Suco", new BigDecimal("8.00"));
        copiar(t, Map.of("unidadeOrigemId", APOTEOSE_ID), 409);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM produtos WHERE unidade_id = ?", Integer.class, UNIDADE_TESTE_ID));
    }

    @Test
    void copiaQuandoDestinoSoTemAdicionais() throws Exception {
        chamar(post("/api/adicionais"), t, Map.of("nome", "Queijo", "descricao", "", "preco", 3.00, "categoria", "Lanches"), 201);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM adicionais WHERE unidade_id = ?", Integer.class, UNIDADE_TESTE_ID));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM produtos WHERE unidade_id = ?", Integer.class, UNIDADE_TESTE_ID));
        JsonNode resultado = copiar(t, Map.of("unidadeOrigemId", APOTEOSE_ID), 201);
        assertEquals(2, resultado.path("produtos").asInt());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM produtos WHERE unidade_id = ?", Integer.class, UNIDADE_TESTE_ID));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM adicionais WHERE unidade_id = ?", Integer.class, UNIDADE_TESTE_ID));
    }

    @Test
    void recusaOrigemInvalida() throws Exception {
        copiar(t, Map.of("unidadeOrigemId", "nao-existe"), 400);
        copiar(t, Map.of("unidadeOrigemId", UNIDADE_TESTE_ID), 400);
        copiar(t, Map.of(), 400);
    }

    @Test
    void operadorNaoCopia() throws Exception {
        criarUsuario(adm, "Operador", "op@teste.com", "op12345", "OPERADOR");
        copiar(login("op@teste.com", "op12345"), Map.of("unidadeOrigemId", APOTEOSE_ID), 403);
    }

    @Test
    void categoriaDeMesmoNomeNaoDuplica() throws Exception {
        chamar(post("/api/categorias"), t, Map.of("nome", "Lanches", "descricao", ""), 201);
        assertEquals(0, copiar(t, Map.of("unidadeOrigemId", APOTEOSE_ID), 201).path("categorias").asInt());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM categorias WHERE unidade_id = ? AND nome = 'Lanches'", Integer.class, UNIDADE_TESTE_ID));
    }

    private JsonNode copiar(String token, Map<String, ?> corpo, int status) throws Exception {
        return chamar(post("/api/admin/cardapio/copiar"), token, corpo, status);
    }

    private JsonNode chamar(MockHttpServletRequestBuilder request, String token, Object corpo, int statusEsperado) throws Exception {
        request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
        if (corpo != null) request.content(json.writeValueAsString(corpo));
        String resposta = mvc.perform(request).andExpect(status().is(statusEsperado)).andReturn().getResponse().getContentAsString();
        return resposta.isBlank() ? json.nullNode() : json.readTree(resposta);
    }
}
