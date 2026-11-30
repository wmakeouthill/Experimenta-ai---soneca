import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../services/auth.service';
import { NotificationService } from '../../../services/notification.service';
import { useCopiarCardapio } from './use-copiar-cardapio';

describe('useCopiarCardapio', () => {
  const apo = { id: 'a', slug: 'apoteose', nome: 'Praça da Apoteose' };
  const lau = { id: 'l', slug: 'laureano', nome: 'Praça da Laureano' };
  let http: HttpTestingController;
  let notificacao: jasmine.SpyObj<NotificationService>;
  let copia: ReturnType<typeof useCopiarCardapio>;

  beforeEach(() => {
    notificacao = jasmine.createSpyObj('NotificationService', ['sucesso', 'erro']);
    TestBed.configureTestingModule({ providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: AuthService, useValue: { unidadeAtual: signal(lau) } },
      { provide: NotificationService, useValue: notificacao },
    ] });
    http = TestBed.inject(HttpTestingController);
    copia = TestBed.runInInjectionContext(() => useCopiarCardapio());
    copia.carregarOrigens();
    http.expectOne('/api/public/unidades').flush([apo, lau]);
  });

  afterEach(() => http.verify());

  it('seleciona as outras unidades', () => {
    expect(copia.origens()).toEqual([apo]);
    expect(copia.origemId()).toBe('a');
  });

  it('envia a origem, impede duplo clique e avisa', async () => {
    const p = copia.copiar();
    expect(copia.copiando()).toBeTrue();
    expect(await copia.copiar()).toBeFalse();
    const req = http.expectOne('/api/admin/cardapio/copiar');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ unidadeOrigemId: 'a' });
    req.flush({ categorias: 2, produtos: 5, adicionais: 1 }, { status: 201, statusText: 'Created' });
    expect(await p).toBeTrue();
    expect(copia.copiando()).toBeFalse();
    expect(notificacao.sucesso).toHaveBeenCalledWith('Cardápio copiado (categorias: 2, produtos: 5, adicionais: 1).');
  });

  it('mostra a mensagem do conflito', async () => {
    const p = copia.copiar();
    http.expectOne('/api/admin/cardapio/copiar').flush(
      { status: 409, error: 'Conflito', message: 'A unidade já tem cardápio' },
      { status: 409, statusText: 'Conflict' });
    expect(await p).toBeFalse();
    expect(notificacao.erro).toHaveBeenCalledWith('A unidade já tem cardápio');
  });

  it('usa mensagem padrão quando não há mensagem', async () => {
    const p = copia.copiar();
    http.expectOne('/api/admin/cardapio/copiar').flush(null, { status: 500, statusText: 'Server Error' });
    expect(await p).toBeFalse();
    expect(notificacao.erro).toHaveBeenCalledWith('Não foi possível copiar o cardápio.');
  });
});
