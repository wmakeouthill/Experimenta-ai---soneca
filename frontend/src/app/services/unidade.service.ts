import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';

export interface UnidadeResumo {
  id: string;
  slug: string;
  nome: string;
}

export function escolherUnidadeInicial(
  unidades: UnidadeResumo[],
  slugUrl?: string | null,
  slugUltima?: string | null
): UnidadeResumo | undefined {
  return unidades.find(unidade => unidade.slug === slugUrl)
    ?? unidades.find(unidade => unidade.slug === slugUltima)
    ?? unidades[0];
}

@Injectable({ providedIn: 'root' })
export class UnidadeService {
  private readonly http = inject(HttpClient);
  readonly daMesa = signal<string | null>(null);

  listarAtivas(): Observable<UnidadeResumo[]> {
    return this.http.get<UnidadeResumo[]>('/api/public/unidades');
  }
}
