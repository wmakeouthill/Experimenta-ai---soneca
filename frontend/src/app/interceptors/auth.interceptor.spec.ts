import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { UnidadeService } from '../services/unidade.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let unidade: UnidadeService;

  beforeEach(() => {
    localStorage.setItem('token', 'jwt-funcionario');
    localStorage.setItem('usuario', JSON.stringify({ id: 'func-1' }));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()]
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    unidade = TestBed.inject(UnidadeService);
  });

  afterEach(() => {
    localStorage.removeItem('token');
    localStorage.removeItem('usuario');
    backend.verify();
  });

  it('comUnidadeDaMesaNaoMandaAuthorization', () => {
    unidade.daMesa.set('l');
    http.get('/api/public/status-loja').subscribe();
    const req = backend.expectOne('/api/public/status-loja');
    expect(req.request.headers.has('Authorization')).toBeFalse();
    req.flush({});
  });

  it('semUnidadeDaMesaMandaAuthorization', () => {
    http.get('/api/public/status-loja').subscribe();
    const req = backend.expectOne('/api/public/status-loja');
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-funcionario');
    req.flush({});
  });
});
