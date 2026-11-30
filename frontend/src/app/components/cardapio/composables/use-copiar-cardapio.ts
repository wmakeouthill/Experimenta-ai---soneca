import { HttpErrorResponse } from '@angular/common/http';
import { inject, signal } from '@angular/core';
import { catchError, firstValueFrom, of } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { NotificationService } from '../../../services/notification.service';
import { ProdutoService } from '../../../services/produto.service';
import { UnidadeResumo, UnidadeService } from '../../../services/unidade.service';

export function useCopiarCardapio() {
  const unidades = inject(UnidadeService);
  const auth = inject(AuthService);
  const produtos = inject(ProdutoService);
  const notificacao = inject(NotificationService);
  const origens = signal<UnidadeResumo[]>([]);
  const origemId = signal('');
  const copiando = signal(false);

  function carregarOrigens(): void {
    unidades.listarAtivas().pipe(catchError(() => of([]))).subscribe(lista => {
      const outras = lista.filter(unidade => unidade.id !== auth.unidadeAtual()?.id);
      origens.set(outras);
      origemId.set(outras[0]?.id ?? '');
    });
  }

  async function copiar(): Promise<boolean> {
    if (copiando()) return false;
    copiando.set(true);
    try {
      const resultado = await firstValueFrom(produtos.copiarCardapio(origemId()));
      notificacao.sucesso(`Cardápio copiado (categorias: ${resultado.categorias}, produtos: ${resultado.produtos}, adicionais: ${resultado.adicionais}).`);
      return true;
    } catch (erro) {
      notificacao.erro((erro as HttpErrorResponse).error?.message || 'Não foi possível copiar o cardápio.');
      return false;
    } finally {
      copiando.set(false);
    }
  }

  return { origens: origens.asReadonly(), origemId, copiando: copiando.asReadonly(), carregarOrigens, copiar };
}
