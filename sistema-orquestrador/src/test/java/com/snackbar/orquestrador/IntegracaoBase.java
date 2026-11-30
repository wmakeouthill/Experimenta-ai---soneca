package com.snackbar.orquestrador;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.snackbar.kernel.unidade.UnidadeContext;

/**
 * Sobe a aplicação contra um MySQL real (Testcontainers) e oferece os helpers
 * HTTP usados pelos testes de integração. O contêiner é singleton e não usa
 * {@code @Container}: com essa anotação o JUnit o para a cada classe e o cache
 * de contexto do Spring quebra.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "jwt.secret=segredo-falso-so-para-teste-de-integracao-0123456789abcdef",
        "pagamento.enabled=true",
        "pagamento.gateway.pix=SIMULADO",
        "pagamento.simulado.webhook-secret=",
        "pagamento.monitor.fixed-delay-ms=3600000",
        "google.client-id=",
        "gemini.project-id="
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
public abstract class IntegracaoBase {

    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0");

    protected static final Set<String> TABELAS_PRESERVADAS = Set.of(
            "DATABASECHANGELOG",
            "DATABASECHANGELOGLOCK",
            "usuarios",
            "unidades",
            "config_animacao",
            "config_impressora",
            "configuracao_pagamento",
            "numero_pedido_sequence");

    protected static final List<String> TABELAS_POR_UNIDADE = List.of(
            "categorias",
            "produtos",
            "adicionais",
            "produtos_adicionais",
            "itens_estoque",
            "mesas",
            "pedidos",
            "pedidos_pendentes_mesa",
            "contas_mesa",
            "sessoes_trabalho",
            "movimentacoes_caixa",
            "pagamentos",
            "configuracao_pagamento",
            "config_impressora",
            "config_animacao",
            "historico_conversas_chat",
            "cliente_favoritos",
            "cliente_avaliacoes");

    protected static final String UNIDADE_TESTE_ID = "00000000-0000-0000-0000-0000000000fe";
    protected static final String LAUREANO_ID = "00000000-0000-0000-0000-000000000002";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected ObjectMapper json;

    @DynamicPropertySource
    static void registrarDatasource(DynamicPropertyRegistry registry) {
        MYSQL.start();
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    protected String loginAdmin() throws Exception {
        return login("admin@snackbar.com", "admin123");
    }

    protected String loginAdminNa(String unidadeId) throws Exception {
        return loginNa("admin@snackbar.com", "admin123", unidadeId);
    }

    protected String loginNa(String emailOuUsuario, String senha, String unidadeId) throws Exception {
        return chamar(post("/api/auth/login"), null, json.writeValueAsString(Map.of(
                "emailOuUsuario", emailOuUsuario,
                "senha", senha,
                "unidadeId", unidadeId)), 200).path("token").asText();
    }

    protected String login(String emailOuUsuario, String senha) throws Exception {
        return autenticar(emailOuUsuario, senha).path("token").asText();
    }

    protected String adminUsuarioId() throws Exception {
        return autenticar("admin@snackbar.com", "admin123").path("usuario").path("id").asText();
    }

    protected String criarUsuario(String token, String nome, String email, String senha, String role) throws Exception {
        JsonNode resposta = chamar(post("/api/admin/usuarios"), token, json.writeValueAsString(Map.of(
                "nome", nome,
                "email", email,
                "senha", senha,
                "role", role)), 201);
        return idDe(resposta);
    }

    protected String abrirSessao(String token) throws Exception {
        JsonNode resposta = chamar(post("/api/sessoes-trabalho"), token, json.writeValueAsString(Map.of(
                "usuarioId", idDoToken(token),
                "valorAbertura", new BigDecimal("100.00"))), 201);
        return idDe(resposta);
    }

    protected String criarProduto(String token, String categoria, String nome, BigDecimal preco) throws Exception {
        garantirCategoria(token, categoria);
        JsonNode resposta = chamar(post("/api/produtos"), token, json.writeValueAsString(Map.of(
                "nome", nome,
                "preco", preco,
                "categoria", categoria)), 201);
        return idDe(resposta);
    }

    protected String criarCliente(String token, String nome, String... telefone) throws Exception {
        return idDe(chamar(post("/api/clientes"), token, json.writeValueAsString(Map.of(
                "nome", nome, "telefone", telefone[0])), 201));
    }

    protected String criarPedidoFinalizado(String token, String clienteId, String produtoId, BigDecimal valor)
            throws Exception {
        String nome = textoObrigatorio(chamar(get("/api/clientes/" + clienteId), token, null, 200), "nome");
        String id = idDe(chamar(post("/api/pedidos"), token, json.writeValueAsString(Map.of(
                "clienteId", clienteId, "clienteNome", nome, "usuarioId", idDoToken(token),
                "itens", List.of(Map.of("produtoId", produtoId, "quantidade", 1)),
                "meiosPagamento", List.of(Map.of("meioPagamento", "DINHEIRO", "valor", valor)))), 201));
        chamar(put("/api/pedidos/" + id + "/status"), token,
                json.writeValueAsString(Map.of("status", "FINALIZADO")), 200);
        return id;
    }

    protected MesaCriada criarMesa(String token, int numero) throws Exception {
        JsonNode resposta = chamar(post("/api/mesas"), token, json.writeValueAsString(Map.of(
                "numero", numero,
                "nome", "Mesa " + numero)), 201);
        return new MesaCriada(idDe(resposta), textoObrigatorio(resposta, "qrCodeToken"));
    }

    protected void criarUnidadeTeste(boolean ativa) {
        jdbc.update(
                "INSERT INTO unidades (id, slug, nome, ativa) VALUES (?, ?, ?, ?)",
                UNIDADE_TESTE_ID, "teste", "Unidade Teste", ativa);
    }

    protected record MesaCriada(String id, String token) {
    }

    @AfterEach
    void limparDados() {
        UnidadeContext.limpar();
        jdbc.execute((ConnectionCallback<Void>) conexao -> {
            try (Statement comando = conexao.createStatement()) {
                comando.execute("SET FOREIGN_KEY_CHECKS=0");
                try {
                    List<String> tabelas = new ArrayList<>();
                    try (ResultSet resultado = comando.executeQuery(
                            "SELECT table_name FROM information_schema.tables "
                                    + "WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'")) {
                        while (resultado.next()) {
                            tabelas.add(resultado.getString(1));
                        }
                    }
                    for (String tabela : tabelas) {
                        if (!TABELAS_PRESERVADAS.contains(tabela)) {
                            comando.execute("TRUNCATE TABLE `" + tabela + "`");
                        }
                    }
                } finally {
                    comando.execute("SET FOREIGN_KEY_CHECKS=1");
                }
            }
            return null;
        });
        jdbc.update("DELETE FROM config_animacao WHERE unidade_id = ?", UNIDADE_TESTE_ID);
        jdbc.update("DELETE FROM config_impressora WHERE unidade_id = ?", UNIDADE_TESTE_ID);
        jdbc.update("DELETE FROM configuracao_pagamento WHERE unidade_id = ?", UNIDADE_TESTE_ID);
        jdbc.update("DELETE FROM unidades WHERE id = ?", UNIDADE_TESTE_ID);
        // As três tabelas ficam preservadas, e a Laureano volta ao estado do 056.
        jdbc.update("DELETE FROM config_impressora WHERE unidade_id = ?", LAUREANO_ID);
        jdbc.update("DELETE FROM config_animacao WHERE unidade_id = ?", LAUREANO_ID);
        jdbc.update(
                "UPDATE configuracao_pagamento SET pix_totem_ativo = FALSE, cartao_totem_ativo = FALSE, "
                        + "pix_mesa_ativo = FALSE, cartao_mesa_ativo = FALSE, modo_mesa = 'PRE_PAGO' "
                        + "WHERE unidade_id = ?",
                LAUREANO_ID);
    }

    private JsonNode autenticar(String emailOuUsuario, String senha) throws Exception {
        return chamar(post("/api/auth/login"), null, json.writeValueAsString(Map.of(
                "emailOuUsuario", emailOuUsuario,
                "senha", senha)), 200);
    }

    private void garantirCategoria(String token, String nome) throws Exception {
        JsonNode categorias = chamar(get("/api/categorias"), token, null, 200);
        if (categorias.isArray()) {
            for (JsonNode categoria : categorias) {
                if (nome.equals(categoria.path("nome").asText())) {
                    return;
                }
            }
        }
        chamar(post("/api/categorias"), token, json.writeValueAsString(Map.of("nome", nome)), 201);
    }

    private JsonNode chamar(MockHttpServletRequestBuilder requisicao, String token, String corpo, int statusEsperado)
            throws Exception {
        requisicao.contentType(APPLICATION_JSON);
        if (token != null) {
            requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (corpo != null) {
            requisicao.content(corpo);
        }
        MvcResult resultado = mvc.perform(requisicao).andExpect(status().is(statusEsperado)).andReturn();
        String resposta = resultado.getResponse().getContentAsString();
        if (resposta.isBlank()) {
            return json.nullNode();
        }
        return json.readTree(resposta);
    }

    private String idDoToken(String token) throws Exception {
        String[] partes = token.split("\\.");
        if (partes.length < 2) {
            throw new IllegalArgumentException("Token sem payload");
        }
        String payload = partes[1];
        int resto = payload.length() % 4;
        if (resto > 0) {
            payload = payload + "=".repeat(4 - resto);
        }
        JsonNode claims = json.readTree(Base64.getUrlDecoder().decode(payload));
        return textoObrigatorio(claims, "id");
    }

    private static String idDe(JsonNode resposta) {
        return textoObrigatorio(resposta, "id");
    }

    private static String textoObrigatorio(JsonNode no, String campo) {
        JsonNode valor = no.get(campo);
        if (valor == null || valor.isNull() || valor.asText().isBlank()) {
            throw new IllegalStateException("Resposta sem " + campo + ": " + no);
        }
        return valor.asText();
    }
}
