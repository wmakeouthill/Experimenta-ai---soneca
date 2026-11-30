package com.snackbar.autenticacao.domain.services;

import com.snackbar.autenticacao.domain.entities.Usuario;
import com.snackbar.kernel.unidade.UnidadeResumo;

public interface JwtService {
    String gerarToken(Usuario usuario, UnidadeResumo unidade);

    String extrairUnidade(String token);

    String extrairEmail(String token);

    String extrairId(String token);

    boolean validarToken(String token);

    String extrairSubject(String token);

    String extrairRole(String token);
}
