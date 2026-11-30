import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

/**
 * Gera uma chave de idempotência única para requisições.
 * Formato: UUID v4 simplificado.
 */
function generateIdempotencyKey(): string {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
    const r = (Math.random() * 16) | 0;
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

export enum StatusPedido {
  PENDENTE = 'PENDENTE',
  PREPARANDO = 'PREPARANDO',
  PRONTO = 'PRONTO',
  FINALIZADO = 'FINALIZADO',
  CANCELADO = 'CANCELADO',
}

export interface ItemPedidoAdicional {
  adicionalId: string;
  adicionalNome: string;
  quantidade: number;
  precoUnitario: number;
  subtotal: number;
}

export interface ItemPedido {
  produtoId: string;
  produtoNome: string;
  quantidade: number;
  precoUnitario: number;
  subtotal: number;
  observacoes?: string;
  adicionais?: ItemPedidoAdicional[];
}

export interface MeioPagamentoDTO {
  meioPagamento: MeioPagamento;
  valor: number;
  valorPagoDinheiro?: number;
  troco?: number;
}

export enum TipoPedido {
  BALCAO = 'BALCAO',
  MESA = 'MESA',
  DELIVERY = 'DELIVERY',
  RETIRADA = 'RETIRADA',
}

/** Painel (TV) onde o pedido aparece; sem piso = aparece nos dois. */
export type Piso = 'TERREO' | 'ANDAR';

export interface Pedido {
  id: string;
  numeroPedido: string;
  /** Posição de chamada na sessão (01, 02). Ausente em pedido sem sessão. */
  numeroExibicao?: string;
  clienteId: string;
  clienteNome: string;
  status: StatusPedido;
  itens: ItemPedido[];
  valorTotal: number;
  observacoes?: string;
  meiosPagamento?: MeioPagamentoDTO[];
  usuarioId?: string;
  sessaoId?: string;
  mesaId?: string;
  numeroMesa?: number;
  nomeClienteMesa?: string;
  dataPedido: string;
  createdAt: string;
  updatedAt: string;
  tipoPedido?: TipoPedido;
  piso?: Piso;
}

export enum MeioPagamento {
  PIX = 'PIX',
  CARTAO_CREDITO = 'CARTAO_CREDITO',
  CARTAO_DEBITO = 'CARTAO_DEBITO',
  VALE_REFEICAO = 'VALE_REFEICAO',
  DINHEIRO = 'DINHEIRO',
}

export interface MeioPagamentoPedido {
  meioPagamento: MeioPagamento;
  valor: number;
  valorPagoDinheiro?: number;
  troco?: number;
}

export interface CriarPedidoRequest {
  clienteId: string;
  clienteNome: string;
  itens: ItemPedidoRequest[];
  observacoes?: string;
  meiosPagamento: MeioPagamentoPedido[];
  usuarioId: string; // Obrigatório - deve ser enviado sempre
  piso?: Piso;
}

export interface ItemPedidoAdicionalRequest {
  adicionalId: string;
  quantidade: number;
}

export interface ItemPedidoRequest {
  produtoId: string;
  quantidade: number;
  observacoes?: string;
  adicionais?: ItemPedidoAdicionalRequest[];
}

export interface AtualizarStatusPedidoRequest {
  status: StatusPedido;
}

@Injectable({
  providedIn: 'root',
})
export class PedidoService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/pedidos';

  // Filtro obrigatório: sem ele o GET traria o histórico inteiro de pedidos
  listar(filters: {
    status?: StatusPedido;
    clienteId?: string;
    dataInicio?: string;
    dataFim?: string;
    sessaoId?: string;
    dataInicioSessao?: string;
    unidade?: string;
  }): Observable<Pedido[]> {
    let params = new HttpParams();

    if (filters.status) {
      params = params.set('status', filters.status);
    }

    if (filters.clienteId) {
      params = params.set('clienteId', filters.clienteId);
    }

    if (filters.dataInicio) {
      params = params.set('dataInicio', filters.dataInicio);
    }

    if (filters.dataFim) {
      params = params.set('dataFim', filters.dataFim);
    }

    if (filters.sessaoId) {
      params = params.set('sessaoId', filters.sessaoId);
    }

    if (filters.dataInicioSessao) {
      params = params.set('dataInicioSessao', filters.dataInicioSessao);
    }

    if (filters.unidade) {
      params = params.set('unidade', filters.unidade);
    }

    return this.http.get<Pedido[]>(this.apiUrl, { params });
  }

  buscarPorId(id: string): Observable<Pedido> {
    return this.http.get<Pedido>(`${this.apiUrl}/${id}`);
  }

  /**
   * Gera uma chave de idempotência única.
   * Deve ser chamado UMA VEZ no componente e reutilizado em caso de retry.
   */
  gerarChaveIdempotencia(): string {
    return generateIdempotencyKey();
  }

  /**
   * Cria um novo pedido.
   * A chave de idempotência deve ser gerada pelo componente chamador
   * para garantir que retries/double-clicks usem a mesma chave.
   */
  criar(pedido: CriarPedidoRequest, idempotencyKey: string): Observable<Pedido> {
    const headers = new HttpHeaders({
      'X-Idempotency-Key': idempotencyKey,
    });
    return this.http.post<Pedido>(this.apiUrl, pedido, { headers });
  }

  atualizarStatus(id: string, status: StatusPedido): Observable<Pedido> {
    return this.http.put<Pedido>(`${this.apiUrl}/${id}/status`, { status });
  }

  cancelar(id: string): Observable<Pedido> {
    return this.http.put<Pedido>(`${this.apiUrl}/${id}/cancelar`, {});
  }

  excluir(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  /**
   * Corrige o troco de um pedido com pagamento em dinheiro.
   * Usado pelo operador quando o cliente não informou o valor pago
   * no momento do pedido e precisa ser corrigido no ato do pagamento.
   */
  corrigirTroco(pedidoId: string, valorPagoDinheiro: number): Observable<Pedido> {
    return this.http.patch<Pedido>(`${this.apiUrl}/${pedidoId}/troco`, { valorPagoDinheiro });
  }

  /**
   * Move o pedido para o painel do térreo ou do 1º andar.
   */
  atualizarPiso(pedidoId: string, piso: Piso): Observable<Pedido> {
    return this.http.patch<Pedido>(`${this.apiUrl}/${pedidoId}/piso`, { piso });
  }
}
