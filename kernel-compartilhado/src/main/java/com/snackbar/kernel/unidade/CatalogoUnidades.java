package com.snackbar.kernel.unidade;

import java.util.List;
import java.util.Optional;

public interface CatalogoUnidades {

    List<UnidadeResumo> listarAtivas();

    Optional<UnidadeResumo> buscarAtiva(String id);

    String padraoId();
}
