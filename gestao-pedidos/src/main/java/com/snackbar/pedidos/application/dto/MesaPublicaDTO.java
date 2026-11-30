package com.snackbar.pedidos.application.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record MesaPublicaDTO(@JsonUnwrapped MesaDTO mesa, String unidadeId, String unidadeNome) {
}
