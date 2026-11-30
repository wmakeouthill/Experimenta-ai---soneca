import { formatarValor } from '../../../../utils/chart.util';
import { linhasPorUnidade } from './vendas-por-cliente-chart.component';

describe('linhasPorUnidade', () => {
  it('semPorUnidadeNaoMostraNada', () => {
    expect(linhasPorUnidade({ clienteId: 'c', clienteNome: 'Ana', valorTotal: 10, quantidadePedidos: 1 })).toEqual([]);
    expect(linhasPorUnidade(undefined)).toEqual([]);
  });

  it('comPorUnidadeMostraUmaLinhaPorUnidade', () => {
    expect(linhasPorUnidade({
      clienteId: 'c', clienteNome: 'Ana', valorTotal: 115, quantidadePedidos: 4,
      porUnidade: [
        { unidadeId: 'a', unidadeNome: 'Praça da Apoteose', quantidadePedidos: 3, valorTotal: 90 },
        { unidadeId: 'l', unidadeNome: 'Praça da Laureano', quantidadePedidos: 1, valorTotal: 25 }
      ]
    })).toEqual([
      'Praça da Apoteose: 3 pedidos · ' + formatarValor(90),
      'Praça da Laureano: 1 pedido · ' + formatarValor(25)
    ]);
  });
});
