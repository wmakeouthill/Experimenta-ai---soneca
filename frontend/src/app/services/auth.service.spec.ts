import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** JWT só com o payload que importa; assinatura irrelevante (quem valida é o backend). */
function jwt(payload: object): string {
  const base64url = btoa(JSON.stringify(payload)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `cabecalho.${base64url}.assinatura`;
}

const agoraEmSegundos = () => Math.floor(Date.now() / 1000);

describe('AuthService.tokenExpirado', () => {
  it('token dentro da validade não está expirado', () => {
    expect(AuthService.tokenExpirado(jwt({ exp: agoraEmSegundos() + 3600, nome: 'Totem Balcão' }))).toBeFalse();
  });

  it('token com exp no passado está expirado', () => {
    expect(AuthService.tokenExpirado(jwt({ exp: agoraEmSegundos() - 1 }))).toBeTrue();
  });

  it('token sem exp ou ilegível conta como expirado', () => {
    expect(AuthService.tokenExpirado(jwt({ id: 'usr-1' }))).toBeTrue();
    expect(AuthService.tokenExpirado('nao-e-um-jwt')).toBeTrue();
  });
});

describe('AuthService unidade', () => {
  const lau = { id: 'l', slug: 'laureano', nome: 'Praça da Laureano' };
  const usuario = { id: '1', nome: 'Operador', email: 'operador@example.com', role: 'OPERADOR', descricaoRole: 'Operador', ativo: true };
  const credenciais = { emailOuUsuario: 'operador', senha: 'senha' };
  const token = jwt({ exp: agoraEmSegundos() + 3600 });

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    });
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
    localStorage.clear();
  });

  it('loginGuardaAUnidade', () => {
    const service = TestBed.inject(AuthService);
    service.login({ ...credenciais, unidadeId: 'l' }).subscribe();
    const request = TestBed.inject(HttpTestingController).expectOne('/api/auth/login');
    expect(request.request.body.unidadeId).toBe('l');
    request.flush({ token, tipo: 'Bearer', usuario, unidade: lau });

    expect(service.unidadeAtual()).toEqual(lau);
    expect(JSON.parse(localStorage.getItem('unidade')!)).toEqual(lau);
  });

  it('logoutLimpaAUnidade', () => {
    const service = TestBed.inject(AuthService);
    spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    service.login({ ...credenciais, unidadeId: 'l' }).subscribe();
    TestBed.inject(HttpTestingController).expectOne('/api/auth/login')
      .flush({ token, tipo: 'Bearer', usuario, unidade: lau });
    service.logout();

    expect(service.unidadeAtual()).toBeNull();
    expect(localStorage.getItem('unidade')).toBeNull();
  });

  it('sessaoAntigaSemUnidade', () => {
    localStorage.setItem('token', token);
    localStorage.setItem('usuario', JSON.stringify(usuario));
    const service = TestBed.inject(AuthService);

    expect(service.estaAutenticado()).toBeTrue();
    expect(service.unidadeAtual()).toBeNull();
  });

  it('restaura a unidade da sessão', () => {
    localStorage.setItem('token', token);
    localStorage.setItem('usuario', JSON.stringify(usuario));
    localStorage.setItem('unidade', JSON.stringify(lau));
    expect(TestBed.inject(AuthService).unidadeAtual()).toEqual(lau);
  });

  it('mantém a sessão quando a unidade armazenada é inválida', () => {
    localStorage.setItem('token', token);
    localStorage.setItem('usuario', JSON.stringify(usuario));
    localStorage.setItem('unidade', '{');
    const service = TestBed.inject(AuthService);

    expect(service.estaAutenticado()).toBeTrue();
    expect(service.unidadeAtual()).toBeNull();
  });

  it('aceita login antigo sem unidade e não conserva unidade anterior', () => {
    const service = TestBed.inject(AuthService);
    service.login({ ...credenciais, unidadeId: 'l' }).subscribe();
    TestBed.inject(HttpTestingController).expectOne('/api/auth/login')
      .flush({ token, tipo: 'Bearer', usuario, unidade: lau });
    service.login(credenciais).subscribe();
    TestBed.inject(HttpTestingController).expectOne('/api/auth/login')
      .flush({ token, tipo: 'Bearer', usuario });

    expect(service.estaAutenticado()).toBeTrue();
    expect(service.unidadeAtual()).toBeNull();
    expect(localStorage.getItem('unidade')).toBeNull();
  });
});
