import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { useRelatorioFinanceiro } from './use-relatorio-financeiro';

describe('useRelatorioFinanceiro', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('semUnidadeFicaComoHoje', () => {
    const financeiro = TestBed.runInInjectionContext(() => useRelatorioFinanceiro());
    const requisicao = httpMock.expectOne(r => r.url === '/api/pedidos');
    expect(requisicao.request.params.get('dataInicioSessao')).toBe(financeiro.dataFiltro());
    expect(requisicao.request.params.has('unidade')).toBeFalse();
    requisicao.flush([]);
  });

  it('alterarUnidadeRecarregaComOParametro', () => {
    const financeiro = TestBed.runInInjectionContext(() => useRelatorioFinanceiro());
    httpMock.expectOne(r => r.url === '/api/pedidos').flush([]);

    financeiro.alterarUnidade('todas');

    const requisicao = httpMock.expectOne(r => r.url === '/api/pedidos');
    expect(requisicao.request.params.get('unidade')).toBe('todas');
    expect(requisicao.request.params.get('dataInicioSessao')).toBe(financeiro.dataFiltro());
    expect(financeiro.unidade()).toBe('todas');
    requisicao.flush([]);
  });
});
