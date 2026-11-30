import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { UnidadeResumo } from '../../services/unidade.service';
import { HeaderComponent } from './header.component';

describe('HeaderComponent unidade', () => {
  const unidadeAtual = signal<UnidadeResumo | null>(null);

  beforeEach(() => {
    unidadeAtual.set(null);
    TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [provideRouter([]), { provide: AuthService, useValue: {
        unidadeAtual, usuarioAtual: signal(null), estaAutenticado: signal(true),
        isAdministrador: signal(false),
      } }],
    });
  });

  it('exibe o nome da unidade', () => {
    unidadeAtual.set({ id: 'a', slug: 'apoteose', nome: 'Praça da Apoteose' });
    const fixture = TestBed.createComponent(HeaderComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Praça da Apoteose');
  });

  it('não exibe unidade quando ausente', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelectorAll('.user-role').length).toBe(1);
  });
});
