package com.snackbar.autenticacao.application.dtos;

import com.snackbar.kernel.unidade.UnidadeResumo;

public record LoginResponse(
    String token,
    String tipo,
    UsuarioDTO usuario,
    UnidadeResumo unidade
) {
    public static LoginResponse of(String token, UsuarioDTO usuario, UnidadeResumo unidade) {
        return new LoginResponse(token, "Bearer", usuario, unidade);
    }
}

