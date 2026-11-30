import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PLATFORM_ID } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, provideRouter } from '@angular/router';
import { LoginComponent } from './login.component';

describe('LoginComponent - unidade', () => {
  const apo = { id: 'a', slug: 'apoteose', nome: 'Praça da Apoteose' };
  const lau = { id: 'l', slug: 'laureano', nome: 'Praça da Laureano' };
  let fixture: ComponentFixture<LoginComponent>;
  let http: HttpTestingController;
  let queryParams: Record<string, string>;

  beforeEach(async () => {
    localStorage.clear();
    queryParams = {};
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { queryParams } } }
      ]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    spyOn(TestBed.inject(Router), 'navigateByUrl').and.resolveTo(true);
  });

  afterEach(() => http.verify());

  function iniciar(): void {
    fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();
  }

  function submeter() {
    fixture.componentInstance.form.patchValue({ emailOuUsuario: 'operador', senha: '123456' });
    fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit'));
    return http.expectOne('/api/auth/login');
  }

  it('comUmaUnidadeNaoMostraOCampoEMandaOId', () => {
    iniciar();
    http.expectOne('/api/public/unidades').flush([apo]);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#unidade')).toBeNull();
    const request = submeter();
    expect(request.request.body.unidadeId).toBe('a');
    request.flush({ token: 'token', tipo: 'Bearer', usuario: { id: '1', nome: 'Operador', email: 'operador@example.com', role: 'OPERADOR', descricaoRole: 'Operador', ativo: true }, unidade: apo });
  });

  it('comDuasUnidadesPreSelecionaOSlugDoReturnUrl', () => {
    queryParams['returnUrl'] = '/autoatendimento?unidade=laureano';
    iniciar();
    http.expectOne('/api/public/unidades').flush([apo, lau]);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('select#unidade')).not.toBeNull();
    expect(fixture.componentInstance.form.get('unidadeId')?.value).toBe('l');
  });

  it('slugDiretoNaUrlVenceOReturnUrl', () => {
    queryParams['unidade'] = 'apoteose';
    queryParams['returnUrl'] = '/autoatendimento?unidade=laureano';
    iniciar();
    http.expectOne('/api/public/unidades').flush([apo, lau]);
    expect(fixture.componentInstance.form.get('unidadeId')?.value).toBe('a');
  });

  it('semSlugUsaAUltimaDoAparelho', () => {
    localStorage.setItem('ultimaUnidade', 'laureano');
    iniciar();
    http.expectOne('/api/public/unidades').flush([apo, lau]);
    expect(fixture.componentInstance.form.get('unidadeId')?.value).toBe('l');
    const request = submeter();
    request.flush({ token: 'token', tipo: 'Bearer', usuario: { id: '1', nome: 'Operador', email: 'operador@example.com', role: 'OPERADOR', descricaoRole: 'Operador', ativo: true }, unidade: apo });
    expect(localStorage.getItem('ultimaUnidade')).toBe('apoteose');
  });

  it('listaFalhouLogaNaPadrao', () => {
    iniciar();
    http.expectOne('/api/public/unidades').flush(null, { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#unidade')).toBeNull();
    expect(fixture.nativeElement.querySelector('.error-message')).toBeNull();
    const request = submeter();
    expect(request.request.body.unidadeId).toBeUndefined();
    request.flush({ token: 'token', tipo: 'Bearer', usuario: { id: '1', nome: 'Operador', email: 'operador@example.com', role: 'OPERADOR', descricaoRole: 'Operador', ativo: true }, unidade: apo });
  });
});

describe('LoginComponent - servidor', () => {
  it('não busca unidades durante a renderização no servidor', async () => {
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: PLATFORM_ID, useValue: 'server' },
        { provide: ActivatedRoute, useValue: { snapshot: { queryParams: {} } } }
      ]
    }).compileComponents();

    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();

    http.expectNone('/api/public/unidades');
    expect(fixture.componentInstance.unidades()).toEqual([]);
    expect(fixture.nativeElement.querySelector('#unidade')).toBeNull();
    http.verify();
  });
});
