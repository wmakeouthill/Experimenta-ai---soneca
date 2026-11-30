import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { MesaService } from '../../services/mesa.service';
import { NotificationService } from '../../services/notification.service';
import { UnidadeResumo } from '../../services/unidade.service';
import { GestaoMesasComponent } from './gestao-mesas.component';

describe('GestaoMesasComponent urlAutoAtendimento', () => {
  const unidadeAtual = signal<UnidadeResumo | null>(null);

  beforeEach(() => {
    unidadeAtual.set(null);
    TestBed.configureTestingModule({
      imports: [GestaoMesasComponent],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { unidadeAtual } },
        { provide: MesaService, useValue: {} },
        { provide: NotificationService, useValue: {} },
      ],
    });
  });

  it('inclui o slug da unidade', () => {
    unidadeAtual.set({ id: 'a', slug: 'apoteose', nome: 'Praça da Apoteose' });
    const component = TestBed.createComponent(GestaoMesasComponent).componentInstance;
    expect(component.urlAutoAtendimento).toBe(window.location.origin + '/autoatendimento?unidade=apoteose');
  });

  it('mantém a URL sem unidade', () => {
    const component = TestBed.createComponent(GestaoMesasComponent).componentInstance;
    expect(component.urlAutoAtendimento).toBe(window.location.origin + '/autoatendimento');
  });
});
