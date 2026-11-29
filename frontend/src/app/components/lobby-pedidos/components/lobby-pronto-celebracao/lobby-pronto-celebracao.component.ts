import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { PedidoCelebrado } from '../../composables/use-celebracao-pronto';
import { LobbyTema } from '../../models/lobby-ui.types';

interface Confete {
  classe: string;
  peca: string;
  left: number;
  delay: number;
  dur: number;
  flip: number;
}

interface PecaCanhao {
  giro: string;
  classe: string;
  delay: number;
}

// PRNG com semente fixa (mulberry32): o confete é sempre o mesmo e é gerado uma vez só.
function sorteio(semente: number): () => number {
  let a = semente >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const r = sorteio(20261129);
const sorteia3 = () => Math.floor(r() * 3);

const CHUVA: Confete[] = Array.from({ length: 90 }, (_, i) => ({
  left: r() * 100,
  classe: `cf cf-v${sorteia3()}`,
  peca: `pc pc-s${sorteia3()} pc-c${i % 6}`,
  delay: r() * 1.8,
  dur: 3.4 + r() * 2.4,
  flip: 0.8 + r() * 1.2,
}));

const canhao = (sinal: number): PecaCanhao[] =>
  Array.from({ length: 26 }, (_, i) => ({
    giro: `rotate(${sinal * (8 + r() * 60)}deg)`,
    classe: `cn cn-d${sorteia3()} pc-s${sorteia3()} pc-c${(i + 3) % 6}`,
    delay: 0.25 + r() * 0.3,
  }));

const CANHAO_ESQ = canhao(1);
const CANHAO_DIR = canhao(-1);

// shortcut: acima de 8 nomes mostra os 7 mais recentes + "+N"; rever se a TV passar a mostrar mais linhas.
const MAX_NOMES = 8;

@Component({
  selector: 'app-lobby-pronto-celebracao',
  standalone: true,
  imports: [NgTemplateOutlet],
  templateUrl: './lobby-pronto-celebracao.component.html',
  styleUrl: './lobby-pronto-celebracao.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '[attr.data-lobby-tema]': 'tema()',
    '[class.saindo]': 'saindo()',
  },
})
export class LobbyProntoCelebracaoComponent {
  readonly pedidos = input.required<PedidoCelebrado[]>();
  readonly saindo = input(false);
  readonly progresso = input(100);
  readonly salva = input(0);
  readonly bonusTexto = input('');
  readonly tema = input<LobbyTema>('escuro');

  readonly chuva = CHUVA;
  readonly canhaoEsq = CANHAO_ESQ;
  readonly canhaoDir = CANHAO_DIR;
  readonly faiscas = [0, 1, 2, 3, 4, 5, 6, 7];

  readonly modo = computed(() => {
    const n = this.pedidos().length;
    return n <= 1 ? 'um' : n <= 3 ? 'poucos' : 'muitos';
  });

  readonly visiveis = computed(() => {
    const pedidos = this.pedidos();
    return pedidos.length > MAX_NOMES ? pedidos.slice(-(MAX_NOMES - 1)) : pedidos;
  });

  readonly maisN = computed(() => this.pedidos().length - this.visiveis().length);

  readonly eyebrow = computed(() => {
    const n = this.pedidos().length;
    return n > 1 ? `${n} pedidos prontos` : 'Pedido pronto';
  });

  /** Uma salva de canhões por bônus; a chave nova recria os elementos e reinicia a animação. */
  readonly salvas = computed(() => (this.salva() ? [this.salva()] : []));
}
