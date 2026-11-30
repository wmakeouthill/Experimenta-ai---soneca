package com.snackbar.kernel.unidade;

import java.util.function.Supplier;

public final class UnidadeContext {

    public static final String SEM_UNIDADE = "SEM_UNIDADE";
    public static final String RAIZ = "RAIZ";

    private static final ThreadLocal<String> UNIDADE = new ThreadLocal<>();

    private UnidadeContext() {
        // Estado por thread — não instanciar
    }

    public static String atual() {
        String unidadeId = UNIDADE.get();
        return unidadeId == null ? SEM_UNIDADE : unidadeId;
    }

    public static boolean isRaiz() {
        return RAIZ.equals(UNIDADE.get());
    }

    public static void definir(String unidadeId) {
        if (unidadeId == null || unidadeId.isBlank()
                || RAIZ.equals(unidadeId)
                || SEM_UNIDADE.equals(unidadeId)) {
            throw new IllegalArgumentException("unidadeId inválido");
        }
        UNIDADE.set(unidadeId);
    }

    public static void definirRaiz() {
        UNIDADE.set(RAIZ);
    }

    public static void limpar() {
        UNIDADE.remove();
    }

    public static <T> T executarComo(String unidadeId, Supplier<T> acao) {
        return executar(() -> definir(unidadeId), acao);
    }

    public static void executarComo(String unidadeId, Runnable acao) {
        executarComo(unidadeId, () -> {
            acao.run();
            return null;
        });
    }

    public static <T> T executarComoRaiz(Supplier<T> acao) {
        return executar(UnidadeContext::definirRaiz, acao);
    }

    public static void executarComoRaiz(Runnable acao) {
        executarComoRaiz(() -> {
            acao.run();
            return null;
        });
    }

    private static <T> T executar(Runnable preparo, Supplier<T> acao) {
        String anterior = UNIDADE.get();
        try {
            preparo.run();
            return acao.get();
        } finally {
            restaurar(anterior);
        }
    }

    private static void restaurar(String anterior) {
        if (anterior == null) {
            UNIDADE.remove();
        } else {
            UNIDADE.set(anterior);
        }
    }
}
