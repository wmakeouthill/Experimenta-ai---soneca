import { HttpClient } from '@angular/common/http';
import { inject, Injectable, NgZone } from '@angular/core';
import { Observable, of } from 'rxjs';
import { catchError, map, retry } from 'rxjs/operators';
import { ConexaoStatus } from '../interceptors/retry-get.interceptor';
import { AuthService } from './auth.service';
import { UnidadeService } from './unidade.service';

/**
 * Status possíveis da loja para pedidos.
 */
export enum StatusLoja {
  /** Loja funcionando normalmente */
  ABERTA = 'ABERTA',
  /** Loja temporariamente indisponível (alta demanda, etc.) */
  PAUSADA = 'PAUSADA',
  /** Não há sessão de trabalho ativa */
  FECHADA = 'FECHADA',
}

/**
 * Resposta do endpoint de status da loja.
 */
export interface StatusLojaResponse {
  status: StatusLoja;
  mensagem: string | null;
  numeroSessao: number | null;
}

/**
 * Serviço para verificar o status da loja (sessão de trabalho).
 * Usado para bloquear pedidos quando a loja está fechada ou pausada.
 */
@Injectable({
  providedIn: 'root',
})
export class StatusLojaService {
  private readonly http = inject(HttpClient);
  private readonly zone = inject(NgZone);
  private readonly conexao = inject(ConexaoStatus);
  private readonly unidadeService = inject(UnidadeService);
  private readonly authService = inject(AuthService);
  private readonly apiUrl = '/api/public/status-loja';

  /**
   * Verifica o status atual da loja (request único).
   *
   * @returns Observable com o status da loja
   */
  verificarStatus(): Observable<StatusLojaResponse> {
    return this.http.get<StatusLojaResponse>(this.apiUrl).pipe(
      catchError(() => {
        // Em caso de erro, assume fechada por segurança
        return of({
          status: StatusLoja.FECHADA,
          mensagem: 'Não foi possível verificar o status da loja.',
          numeroSessao: null,
        });
      })
    );
  }

  /**
   * Conecta ao stream de eventos da loja (SSE).
   * Recebe atualizações em tempo real quando o status muda.
   */
  conectarStream(): Observable<StatusLojaResponse> {
    return new Observable<StatusLojaResponse>(observer => {
      const unidade = this.unidadeService.daMesa() ?? this.authService.unidadeAtual()?.id;
      const url = `${this.apiUrl}/stream${unidade ? `?unidade=${encodeURIComponent(unidade)}` : ''}`;
      const eventSource = new EventSource(url);

      // Listener para status (mudança real)
      eventSource.addEventListener('status', (event: MessageEvent) => {
        this.zone.run(() => {
          try {
            const data = JSON.parse(event.data) as StatusLojaResponse;
            observer.next(data);
          } catch (e) {
            console.error('Erro ao processar evento de status:', e);
          }
        });
      });

      // Totem parado não faz outra requisição: sem isto o "Reconectando…" ficava depois do backend voltar
      eventSource.onopen = () => {
        this.zone.run(() => this.conexao.reconectando.set(false));
      };

      // Listener para ping (heartbeat) - apenas para manter conexão
      eventSource.addEventListener('ping', () => {
        // Heartbeat - conexão ativa
      });

      // CONNECTING: o próprio EventSource reconecta. CLOSED (ex.: 502 durante deploy):
      // ele desiste de vez, então sinaliza erro e o retry abre uma conexão nova.
      eventSource.onerror = () => {
        if (eventSource.readyState === EventSource.CLOSED) {
          observer.error(new Error('Conexão SSE de status da loja fechada'));
        }
      };

      return () => {
        eventSource.close();
      };
    }).pipe(retry({ delay: 5000 }));
  }

  /**
   * Verifica se a loja está aberta para receber pedidos.
   */
  estaAberta(): Observable<boolean> {
    return this.verificarStatus().pipe(map(response => response.status === StatusLoja.ABERTA));
  }
}
