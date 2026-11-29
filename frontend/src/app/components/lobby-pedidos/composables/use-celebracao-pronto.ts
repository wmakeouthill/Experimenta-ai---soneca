import { NgZone, computed, inject, signal } from '@angular/core';
import { Pedido } from '../../../services/pedido.service';
import { FormatoUtil } from '../../../utils/formato.util';

export const CELEBRACAO_BASE_MS = 5000;
export const CELEBRACAO_EXTRA_MS = 3000;
const SAIDA_MS = 600;
const BONUS_MS = 2200;
const TICK_MS = 100;

export interface PedidoCelebrado {
  id: string;
  numero: string;
  nome: string;
  /** Atrasos em segundos: entrada do chip, faixa de brilho e faíscas. */
  atraso: number;
  brilho: number;
  faisca: number;
}

export interface EstadoCelebracao {
  pedidos: PedidoCelebrado[];
  inicio: number;
  fimEm: number;
  bonusSeq: number;
  bonusAte: number;
  bonusTexto: string;
}

export const CELEBRACAO_VAZIA: EstadoCelebracao = {
  pedidos: [],
  inicio: 0,
  fimEm: 0,
  bonusSeq: 0,
  bonusAte: 0,
  bonusTexto: '',
};

// Mesmo número curto do order-card: posição na sessão ou os 3 últimos dígitos.
function numeroCurto(pedido: Pedido): string {
  if (pedido.numeroExibicao) return pedido.numeroExibicao;
  const digitos = pedido.numeroPedido.replace(/\D/g, '');
  if (!digitos) return pedido.numeroPedido;
  return digitos.length > 3 ? digitos.slice(-3) : digitos;
}

function paraCelebrado(pedido: Pedido, atraso: number): PedidoCelebrado {
  return {
    id: pedido.id,
    numero: numeroCurto(pedido),
    nome: FormatoUtil.limitarPalavras(pedido.clienteNome, 3).toUpperCase(),
    atraso,
    brilho: atraso + 0.55,
    faisca: atraso + 0.2,
  };
}

/**
 * Festa nova dura base + extra × (n − 1).
 * Cada pedido que fica pronto com a festa no ar entra na lista e soma +extra.
 */
export function acumularCelebracao(
  estado: EstadoCelebracao,
  prontos: Pedido[],
  agora: number
): EstadoCelebracao {
  const ativa = estado.fimEm > agora;
  const jaNaTela = new Set(ativa ? estado.pedidos.map(p => p.id) : []);
  const novos = prontos.filter(p => !jaNaTela.has(p.id));
  if (!novos.length) return estado;

  if (!ativa) {
    return {
      ...estado,
      pedidos: novos.map((p, i) => paraCelebrado(p, 0.6 + i * 0.14)),
      inicio: agora,
      fimEm: agora + CELEBRACAO_BASE_MS + CELEBRACAO_EXTRA_MS * (novos.length - 1),
      bonusAte: 0,
    };
  }

  const mais = CELEBRACAO_EXTRA_MS * novos.length;
  return {
    pedidos: [...estado.pedidos, ...novos.map((p, i) => paraCelebrado(p, 0.05 + i * 0.14))],
    inicio: estado.inicio,
    fimEm: estado.fimEm + mais,
    bonusSeq: estado.bonusSeq + 1,
    bonusAte: agora + BONUS_MS,
    bonusTexto: `+${mais / 1000}s`,
  };
}

/** Estado e relógio da celebração "lanche pronto" do lobby. */
export function useCelebracaoPronto() {
  const ngZone = inject(NgZone);
  const estado = signal<EstadoCelebracao>(CELEBRACAO_VAZIA);
  const agora = signal(0);
  let timer: ReturnType<typeof setInterval> | null = null;

  const restante = computed(() => Math.max(0, estado().fimEm - agora()));
  const ativo = computed(() => restante() > 0);
  const fase = computed(() => (!ativo() ? 'off' : restante() > SAIDA_MS ? 'on' : 'saindo'));
  const progresso = computed(() => {
    const e = estado();
    return (restante() / Math.max(1, e.fimEm - e.inicio)) * 100;
  });
  const salva = computed(() => (estado().bonusAte > agora() ? estado().bonusSeq : 0));

  const parar = () => {
    if (timer) clearInterval(timer);
    timer = null;
  };

  // Relógio monotônico: ajuste de hora da TV não trava nem encurta a festa.
  const tick = () => {
    const t = performance.now();
    ngZone.run(() => {
      agora.set(t);
      if (estado().fimEm <= t) {
        estado.set(CELEBRACAO_VAZIA);
        parar();
      }
    });
  };

  const celebrar = (prontos: Pedido[]) => {
    const t = performance.now();
    estado.set(acumularCelebracao(estado(), prontos, t));
    agora.set(t);
    if (!timer && ativo()) {
      ngZone.runOutsideAngular(() => {
        timer = setInterval(tick, TICK_MS);
      });
    }
  };

  return { estado: estado.asReadonly(), ativo, fase, progresso, salva, celebrar, parar };
}
