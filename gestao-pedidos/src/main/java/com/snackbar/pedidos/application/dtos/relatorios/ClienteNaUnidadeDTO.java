package com.snackbar.pedidos.application.dtos.relatorios;

public record ClienteNaUnidadeDTO(String unidadeId, String unidadeNome, long quantidadePedidos, double valorTotal) {
}
