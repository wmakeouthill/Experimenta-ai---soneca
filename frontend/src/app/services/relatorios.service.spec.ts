import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { FiltroRelatorioTemporal } from '../models/relatorios.model';
import { RelatoriosService } from './relatorios.service';

describe('RelatoriosService', () => {
  let service: RelatoriosService;
  let httpMock: HttpTestingController;
  const base: FiltroRelatorioTemporal = { granularidade: 'DIA', dataReferencia: '2026-11-29' };

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(RelatoriosService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('filtroComUnidadeMandaOParametro', () => {
    service.obterIndicadores({ ...base, unidade: 'todas' }).subscribe();
    const request = httpMock.expectOne(r => r.url === '/api/relatorios/vendas/indicadores');
    expect(request.request.params.get('unidade')).toBe('todas');
    request.flush({});
  });

  it('filtroSemUnidadeNaoMandaOParametro', () => {
    service.obterIndicadores(base).subscribe();
    const request = httpMock.expectOne(r => r.url === '/api/relatorios/vendas/indicadores');
    expect(request.request.params.has('unidade')).toBeFalse();
    request.flush({});
  });

  it('clientesLevaUnidadeELimite', () => {
    service.obterDistribuicaoClientes({ ...base, unidade: 'l' }).subscribe();
    const request = httpMock.expectOne(r => r.url === '/api/relatorios/vendas/clientes');
    expect(request.request.params.get('unidade')).toBe('l');
    expect(request.request.params.get('limite')).toBe('20');
    request.flush([]);
  });
});
