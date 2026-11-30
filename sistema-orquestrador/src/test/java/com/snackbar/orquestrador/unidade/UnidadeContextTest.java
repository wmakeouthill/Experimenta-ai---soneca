package com.snackbar.orquestrador.unidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.snackbar.kernel.unidade.UnidadeContext;

class UnidadeContextTest {

    @AfterEach
    void limpar() {
        UnidadeContext.limpar();
    }

    @Test
    void semNadaDefinidoAtualESemUnidade() {
        assertEquals(UnidadeContext.SEM_UNIDADE, UnidadeContext.atual());
        assertFalse(UnidadeContext.isRaiz());
    }

    @Test
    void definirELimpar() {
        UnidadeContext.definir("u1");
        assertEquals("u1", UnidadeContext.atual());

        UnidadeContext.limpar();
        assertEquals(UnidadeContext.SEM_UNIDADE, UnidadeContext.atual());
    }

    @Test
    void definirRejeitaVazioESentinelas() {
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(null));
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(" "));
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(UnidadeContext.RAIZ));
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(UnidadeContext.SEM_UNIDADE));
        assertEquals(UnidadeContext.SEM_UNIDADE, UnidadeContext.atual());
        assertFalse(UnidadeContext.isRaiz());

        UnidadeContext.definir("u1");
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(null));
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(" "));
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(UnidadeContext.RAIZ));
        assertThrows(IllegalArgumentException.class, () -> UnidadeContext.definir(UnidadeContext.SEM_UNIDADE));
        assertEquals("u1", UnidadeContext.atual());
    }

    @Test
    void executarComoRestauraOAnteriorMesmoComExcecao() {
        UnidadeContext.definir("u1");

        RuntimeException lancada = assertThrows(RuntimeException.class, () ->
                UnidadeContext.executarComo("u2", (Runnable) () -> {
                    assertEquals("u2", UnidadeContext.atual());
                    assertFalse(UnidadeContext.isRaiz());
                    throw new RuntimeException("falhou");
                }));

        assertEquals("falhou", lancada.getMessage());
        assertEquals("u1", UnidadeContext.atual());

        String retorno = UnidadeContext.executarComo("u2", () -> {
            assertEquals("u2", UnidadeContext.atual());
            return "ok";
        });

        assertEquals("ok", retorno);
        assertEquals("u1", UnidadeContext.atual());
    }

    @Test
    void executarComoRaizMarcaRaizERestaura() {
        UnidadeContext.executarComoRaiz(() -> {
            assertTrue(UnidadeContext.isRaiz());
            assertEquals(UnidadeContext.RAIZ, UnidadeContext.atual());
        });
        assertEquals(UnidadeContext.SEM_UNIDADE, UnidadeContext.atual());
        assertFalse(UnidadeContext.isRaiz());

        UnidadeContext.definir("u1");
        String retorno = UnidadeContext.executarComoRaiz(() -> {
            assertTrue(UnidadeContext.isRaiz());
            assertEquals(UnidadeContext.RAIZ, UnidadeContext.atual());
            return "raiz";
        });

        assertEquals("raiz", retorno);
        assertEquals("u1", UnidadeContext.atual());
        assertFalse(UnidadeContext.isRaiz());
    }

    @Test
    void contextoEPorThread() throws Exception {
        UnidadeContext.definir("u1");

        AtomicReference<String> visto = new AtomicReference<>();
        Thread.ofVirtual().start(() -> visto.set(UnidadeContext.atual())).join();

        assertEquals(UnidadeContext.SEM_UNIDADE, visto.get());
        assertEquals("u1", UnidadeContext.atual());
    }
}
