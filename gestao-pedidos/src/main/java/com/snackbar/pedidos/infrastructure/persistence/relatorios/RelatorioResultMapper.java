package com.snackbar.pedidos.infrastructure.persistence.relatorios;

import com.snackbar.pedidos.application.dtos.relatorios.CategoriaVendasResumoDTO;
import com.snackbar.pedidos.application.dtos.relatorios.ClienteNaUnidadeDTO;
import com.snackbar.pedidos.application.dtos.relatorios.DistribuicaoClientesDTO;
import com.snackbar.pedidos.application.dtos.relatorios.DistribuicaoHorariaDTO;
import com.snackbar.pedidos.application.dtos.relatorios.DistribuicaoMeioPagamentoDTO;
import com.snackbar.pedidos.application.dtos.relatorios.PedidosPorHorarioDTO;
import com.snackbar.pedidos.application.dtos.relatorios.ProdutoMaisVendidoDTO;
import com.snackbar.pedidos.application.dtos.relatorios.QuantidadePorCategoriaDTO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

final class RelatorioResultMapper {

    private RelatorioResultMapper() {
    }

    static List<CategoriaVendasResumoDTO> categorias(List<?> registros) {
        return registros.stream()
                .map(Object[].class::cast)
                .map(registro -> new CategoriaVendasResumoDTO(
                        Objects.toString(registro[0], "sem_categoria"),
                        Objects.toString(registro[0], "Sem categoria"),
                        toDecimal(registro[1]).doubleValue(),
                        toLong(registro[2])))
                .toList();
    }

    static List<QuantidadePorCategoriaDTO> quantidadePorCategoria(List<?> registros) {
        return registros.stream()
                .map(Object[].class::cast)
                .map(registro -> new QuantidadePorCategoriaDTO(
                        Objects.toString(registro[0], ""),
                        Objects.toString(registro[1], "Sem categoria"),
                        toLong(registro[2])))
                .toList();
    }

    static List<ProdutoMaisVendidoDTO> produtos(List<?> registros) {
        return registros.stream()
                .map(Object[].class::cast)
                .map(registro -> new ProdutoMaisVendidoDTO(
                        Objects.toString(registro[0], ""),
                        Objects.toString(registro[1], "Produto"),
                        toLong(registro[2]),
                        toDecimal(registro[3]).doubleValue()))
                .toList();
    }

    static List<DistribuicaoHorariaDTO> horarios(List<?> registros) {
        return registros.stream()
                .map(Object[].class::cast)
                .map(registro -> new DistribuicaoHorariaDTO(
                        Objects.toString(registro[0], "00"),
                        toDecimal(registro[1]).doubleValue(),
                        toLong(registro[2])))
                .toList();
    }

    static List<PedidosPorHorarioDTO> pedidosPorHorario(List<?> registros) {
        return registros.stream()
                .map(Object[].class::cast)
                .map(registro -> new PedidosPorHorarioDTO(
                        Objects.toString(registro[0], "00"),
                        toLong(registro[1]),
                        toDecimal(registro[2]).doubleValue()))
                .toList();
    }

    static List<DistribuicaoClientesDTO> clientes(List<?> registros, Map<List<String>, List<ClienteNaUnidadeDTO>> porCliente) {
        return registros.stream()
                .map(Object[].class::cast)
                .map(registro -> new DistribuicaoClientesDTO(
                        Objects.toString(registro[0], ""),
                        Objects.toString(registro[1], "Cliente"),
                        toDecimal(registro[2]).doubleValue(),
                        toLong(registro[3]),
                        porCliente == null ? null : porCliente.getOrDefault(chaveCliente(registro), List.of())))
                .toList();
    }

    static Map<List<String>, List<ClienteNaUnidadeDTO>> clientesPorUnidade(List<?> registros) {
        return registros.stream().map(Object[].class::cast).collect(Collectors.groupingBy(
                RelatorioResultMapper::chaveCliente,
                Collectors.mapping(registro -> new ClienteNaUnidadeDTO(
                        Objects.toString(registro[2], ""), Objects.toString(registro[3], ""),
                        toLong(registro[4]), toDecimal(registro[5]).doubleValue()), Collectors.toList())));
    }

    private static List<String> chaveCliente(Object[] registro) {
        return List.of(Objects.toString(registro[0], ""), Objects.toString(registro[1], ""));
    }

    static List<DistribuicaoMeioPagamentoDTO> meiosPagamento(List<?> registros) {
        return registros.stream()
                .map(Object[].class::cast)
                .map(registro -> new DistribuicaoMeioPagamentoDTO(
                        Objects.toString(registro[0], "NÃO INFORMADO"),
                        toDecimal(registro[1]).doubleValue(),
                        toLong(registro[2])))
                .toList();
    }

    private static BigDecimal toDecimal(Object valor) {
        if (valor instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(valor.toString());
    }

    private static long toLong(Object valor) {
        if (valor == null) {
            return 0L;
        }
        return ((Number) valor).longValue();
    }
}
