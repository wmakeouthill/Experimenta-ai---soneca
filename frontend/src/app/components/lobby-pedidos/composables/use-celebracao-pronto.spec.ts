import { Pedido, StatusPedido } from '../../../services/pedido.service';
import { CELEBRACAO_VAZIA, acumularCelebracao } from './use-celebracao-pronto';

const pedido = (id: string, clienteNome = 'Ana Paula Souza Lima'): Pedido =>
  ({ id, numeroPedido: `PED-00${id}42`, clienteNome, status: StatusPedido.PRONTO }) as Pedido;

describe('acumularCelebracao', () => {
  it('um pedido pronto celebra por 5 s com nome e número curtos', () => {
    const e = acumularCelebracao(CELEBRACAO_VAZIA, [pedido('1')], 1000);
    expect(e.fimEm).toBe(6000);
    expect(e.pedidos[0].nome).toBe('ANA PAULA SOUZA');
    expect(e.pedidos[0].numero).toBe('142');
  });

  it('três prontos de uma vez somam 3 s por pedido a mais', () => {
    const e = acumularCelebracao(CELEBRACAO_VAZIA, [pedido('1'), pedido('2'), pedido('3')], 0);
    expect(e.fimEm).toBe(11000);
    expect(e.pedidos.length).toBe(3);
  });

  it('pedido que chega com a festa no ar acumula o nome e soma +3 s', () => {
    const festa = acumularCelebracao(CELEBRACAO_VAZIA, [pedido('1')], 0);
    const e = acumularCelebracao(festa, [pedido('2')], 2000);
    expect(e.pedidos.map(p => p.id)).toEqual(['1', '2']);
    expect(e.fimEm).toBe(8000);
    expect(e.bonusTexto).toBe('+3s');
    expect(e.bonusAte).toBe(4200);
  });

  it('ignora pedido que já está na tela', () => {
    const festa = acumularCelebracao(CELEBRACAO_VAZIA, [pedido('1')], 0);
    expect(acumularCelebracao(festa, [pedido('1')], 1000)).toBe(festa);
  });
});
