import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Observable, of, throwError } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { UnidadeResumo, UnidadeService } from '../../../services/unidade.service';
import { SeletorUnidadeComponent } from './seletor-unidade.component';

describe('SeletorUnidadeComponent', () => {
  const apo = { id: 'a', slug: 'apoteose', nome: 'Praça da Apoteose' };
  const lau = { id: 'l', slug: 'laureano', nome: 'Praça da Laureano' };
  let lista: Observable<UnidadeResumo[]>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [SeletorUnidadeComponent],
      providers: [
        { provide: UnidadeService, useValue: { listarAtivas: () => lista } },
        { provide: AuthService, useValue: { unidadeAtual: signal(lau) } }
      ]
    });
  });

  it('comUmaUnidadeNaoAparece', () => {
    lista = of([apo]);
    const fixture = TestBed.createComponent(SeletorUnidadeComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('select')).toBeNull();
  });

  it('listaFalhouNaoAparece', () => {
    lista = throwError(() => new Error('offline'));
    const fixture = TestBed.createComponent(SeletorUnidadeComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('select')).toBeNull();
  });

  it('comDuasMostraAsUnidadesETodasEMarcaADaSessao', () => {
    lista = of([apo, lau]);
    const fixture = TestBed.createComponent(SeletorUnidadeComponent);
    fixture.detectChanges();
    const select: HTMLSelectElement = fixture.nativeElement.querySelector('select');
    expect(Array.from(select.options, option => option.textContent?.trim())).toEqual([
      'Praça da Apoteose', 'Praça da Laureano', 'Todas'
    ]);
    expect(select.value).toBe('l');
    expect(fixture.nativeElement.querySelector('label[for="filtroUnidade"]')).not.toBeNull();
  });

  it('valorTodasMarcaTodas', () => {
    lista = of([apo, lau]);
    const fixture = TestBed.createComponent(SeletorUnidadeComponent);
    fixture.componentRef.setInput('valor', 'todas');
    fixture.detectChanges();
    const select: HTMLSelectElement = fixture.nativeElement.querySelector('select');
    expect(select.value).toBe('todas');
  });

  it('trocarEmiteAEscolha', () => {
    lista = of([apo, lau]);
    const fixture = TestBed.createComponent(SeletorUnidadeComponent);
    fixture.detectChanges();
    const escolha = jasmine.createSpy('escolha');
    fixture.componentInstance.mudou.subscribe(escolha);
    const select: HTMLSelectElement = fixture.nativeElement.querySelector('select');
    select.value = 'todas';
    select.dispatchEvent(new Event('change'));
    expect(escolha).toHaveBeenCalledWith('todas');
  });
});
