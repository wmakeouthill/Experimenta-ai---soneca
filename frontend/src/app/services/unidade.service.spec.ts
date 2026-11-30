import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { escolherUnidadeInicial, UnidadeService } from './unidade.service';

const apo = { id: 'a', slug: 'apoteose', nome: 'Praça da Apoteose' };
const lau = { id: 'l', slug: 'laureano', nome: 'Praça da Laureano' };

describe('escolherUnidadeInicial', () => {
  it('prioriza o slug da URL', () => {
    expect(escolherUnidadeInicial([apo, lau], 'laureano', 'apoteose')).toEqual(lau);
  });

  it('usa a última unidade quando o slug da URL é desconhecido', () => {
    expect(escolherUnidadeInicial([apo, lau], 'inexistente', 'laureano')).toEqual(lau);
  });

  it('usa a primeira unidade quando não há slug válido', () => {
    expect(escolherUnidadeInicial([apo, lau], null, null)).toEqual(apo);
    expect(escolherUnidadeInicial([apo, lau], 'laureanoo', null)).toEqual(apo);
  });

  it('retorna undefined para a lista vazia', () => {
    expect(escolherUnidadeInicial([], 'laureano', null)).toBeUndefined();
  });
});

describe('UnidadeService', () => {
  beforeEach(() => TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()]
  }));

  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('lista unidades ativas pela API pública', () => {
    const service = TestBed.inject(UnidadeService);
    service.listarAtivas().subscribe(unidades => expect(unidades).toEqual([apo, lau]));

    const request = TestBed.inject(HttpTestingController).expectOne('/api/public/unidades');
    expect(request.request.method).toBe('GET');
    request.flush([apo, lau]);
  });
});
