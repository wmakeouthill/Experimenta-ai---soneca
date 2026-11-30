import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, of } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { UnidadeService } from '../../../services/unidade.service';

@Component({
  selector: 'app-seletor-unidade',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (unidades().length > 1) {
      <label for="filtroUnidade">Unidade:</label>
      <select id="filtroUnidade" (change)="aoMudar($event)">
        @for (u of unidades(); track u.id) {
          <option [value]="u.id" [selected]="u.id === selecionada()">{{ u.nome }}</option>
        }
        <option value="todas" [selected]="selecionada() === 'todas'">Todas</option>
      </select>
    }
  `
})
export class SeletorUnidadeComponent {
  private readonly unidadeService = inject(UnidadeService);
  private readonly authService = inject(AuthService);

  readonly valor = input<string | undefined>(undefined);
  readonly mudou = output<string>();
  readonly unidades = toSignal(this.unidadeService.listarAtivas().pipe(catchError(() => of([]))), { initialValue: [] });
  readonly selecionada = computed(() => this.valor() ?? this.authService.unidadeAtual()?.id ?? '');

  aoMudar(event: Event): void {
    this.mudou.emit((event.target as HTMLSelectElement).value);
  }
}
