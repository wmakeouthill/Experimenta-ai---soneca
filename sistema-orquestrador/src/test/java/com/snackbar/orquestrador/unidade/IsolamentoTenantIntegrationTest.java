package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import com.snackbar.cardapio.infrastructure.persistence.CategoriaEntity;
import com.snackbar.kernel.unidade.UnidadeContext;
import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

class IsolamentoTenantIntegrationTest extends IntegracaoBase {

    private static final String TESTE = "00000000-0000-0000-0000-0000000000ff";

    @Autowired
    private TransactionTemplate tx;

    @PersistenceContext
    private EntityManager em;

    @BeforeEach
    void inserirUnidadeTeste() {
        apagarUnidadeTeste();
        jdbc.update(
                "INSERT INTO unidades (id, slug, nome, ativa) VALUES (?, ?, ?, ?)",
                TESTE, "isolamento-ff", "Unidade Isolamento", true);
    }

    @AfterEach
    void removerUnidadeTeste() {
        apagarUnidadeTeste();
    }

    @Test
    void requisicaoGravaNaUnidadePadrao() throws Exception {
        String produtoId = criarProduto(loginAdmin(), "Lanches", "X", new BigDecimal("10.00"));

        assertEquals(Unidades.APOTEOSE_ID, unidadeDe("produtos", produtoId));
        String categoriaId = jdbc.queryForObject(
                "SELECT id FROM categorias WHERE nome = ?", String.class, "Lanches");
        assertEquals(Unidades.APOTEOSE_ID, unidadeDe("categorias", categoriaId));
    }

    @Test
    void contextoNaoVazaDaRequisicaoESemContextoNaoLeNada() throws Exception {
        criarProduto(loginAdmin(), "Lanches", "X", new BigDecimal("10.00"));

        assertEquals(UnidadeContext.SEM_UNIDADE, UnidadeContext.atual());

        Long semContexto = tx.execute(status -> contarCategorias());
        assertEquals(0L, semContexto);

        Long naApoteose = UnidadeContext.executarComo(Unidades.APOTEOSE_ID, () -> tx.execute(status -> contarCategorias()));
        assertEquals(1L, naApoteose);
    }

    @Test
    void findByIdNaoAchaLinhaDeOutraUnidade() {
        String idApoteose = UUID.randomUUID().toString();
        String idTeste = UUID.randomUUID().toString();
        inserirCategoria(idApoteose, "Da Apoteose", Unidades.APOTEOSE_ID);
        inserirCategoria(idTeste, "Da outra", TESTE);

        CategoriaEntity invisivel = UnidadeContext.executarComo(Unidades.APOTEOSE_ID,
                () -> tx.execute(status -> em.find(CategoriaEntity.class, idTeste)));
        assertNull(invisivel);

        UnidadeContext.executarComoRaiz(() -> tx.execute(status -> {
            assertNotNull(em.find(CategoriaEntity.class, idTeste));
            assertEquals(2L, contarCategorias());
            return null;
        }));
    }

    @Test
    void insertSemContextoFalhaNaFk() {
        UnidadeContext.limpar();
        RuntimeException erro = assertThrows(RuntimeException.class, () -> tx.execute(status -> {
            em.persist(categoria(UUID.randomUUID().toString(), "sem contexto"));
            em.flush();
            return null;
        }));
        assertCausaRaizContemFk(erro);
    }

    @Test
    void raizSoGravaComUnidadeExplicita() {
        RuntimeException erro = assertThrows(RuntimeException.class, () -> UnidadeContext.executarComoRaiz(() ->
                tx.execute(status -> {
                    em.persist(categoria(UUID.randomUUID().toString(), "raiz sem id"));
                    em.flush();
                    return null;
                })));
        assertCausaRaizContemFk(erro);

        String id = UUID.randomUUID().toString();
        UnidadeContext.executarComoRaiz(() -> tx.execute(status -> {
            em.persist(CategoriaEntity.builder()
                    .id(id)
                    .nome("explicita")
                    .ativa(true)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .unidadeId(Unidades.APOTEOSE_ID)
                    .build());
            em.flush();
            return null;
        }));

        assertEquals(Unidades.APOTEOSE_ID, unidadeDe("categorias", id));
    }

    @Test
    void unidadeIdNaoMudaNoUpdate() {
        String id = UUID.randomUUID().toString();
        UnidadeContext.executarComo(Unidades.APOTEOSE_ID, () -> tx.execute(status -> {
            em.persist(categoria(id, "original"));
            em.flush();
            return null;
        }));

        UnidadeContext.executarComoRaiz(() -> tx.execute(status -> {
            CategoriaEntity categoria = em.find(CategoriaEntity.class, id);
            assertNotNull(categoria);
            categoria.setUnidadeId(TESTE);
            categoria.setNome("novo");
            em.flush();
            return null;
        }));

        assertEquals("novo", jdbc.queryForObject("SELECT nome FROM categorias WHERE id = ?", String.class, id));
        assertEquals(Unidades.APOTEOSE_ID, unidadeDe("categorias", id));
    }

    private void inserirCategoria(String id, String nome, String unidadeId) {
        jdbc.update(
                "INSERT INTO categorias (id, nome, ativa, created_at, updated_at, unidade_id) VALUES (?, ?, ?, ?, ?, ?)",
                id, nome, true, LocalDateTime.now(), LocalDateTime.now(), unidadeId);
    }

    private CategoriaEntity categoria(String id, String nome) {
        return CategoriaEntity.builder()
                .id(id)
                .nome(nome)
                .ativa(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private long contarCategorias() {
        return em.createQuery("select count(c) from CategoriaEntity c", Long.class).getSingleResult();
    }

    private String unidadeDe(String tabela, String id) {
        return jdbc.queryForObject("SELECT unidade_id FROM `" + tabela + "` WHERE id = ?", String.class, id);
    }

    private void apagarUnidadeTeste() {
        for (int indice = TABELAS_POR_UNIDADE.size() - 1; indice >= 0; indice--) {
            jdbc.update("DELETE FROM `" + TABELAS_POR_UNIDADE.get(indice) + "` WHERE unidade_id = ?", TESTE);
        }
        jdbc.update("DELETE FROM unidades WHERE id = ?", TESTE);
    }

    private static void assertCausaRaizContemFk(Throwable erro) {
        Throwable raiz = erro;
        StringBuilder cadeia = new StringBuilder();
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            cadeia.append(raiz.getClass().getName()).append(": ").append(raiz.getMessage()).append(" || ");
            raiz = raiz.getCause();
        }
        cadeia.append(raiz.getClass().getName()).append(": ").append(raiz.getMessage());
        String mensagem = raiz.getMessage() == null ? "" : raiz.getMessage();
        assertTrue(mensagem.contains("fk_categorias_unidade"), cadeia.toString());
    }
}
