package com.snackbar.pedidos.application.dtos.relatorios;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public record DistribuicaoClientesDTO(
        String clienteId,
        String clienteNome,
        double valorTotal,
        long quantidadePedidos,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<ClienteNaUnidadeDTO> porUnidade
) {
}

