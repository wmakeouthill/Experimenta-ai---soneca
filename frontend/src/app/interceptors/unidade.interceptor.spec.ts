import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { UnidadeService } from '../services/unidade.service';
import { unidadeInterceptor } from './unidade.interceptor';

describe('unidadeInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let unidade: UnidadeService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([unidadeInterceptor])), provideHttpClientTesting()]
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    unidade = TestBed.inject(UnidadeService);
  });

  afterEach(() => backend.verify());

  it('semUnidadeDaMesaNaoMandaHeader', () => {
    http.get('/api/v1/pagamentos/config').subscribe();
    const req = backend.expectOne('/api/v1/pagamentos/config');
    expect(req.request.headers.has('X-Unidade')).toBeFalse();
    req.flush({});
  });

  it('comUnidadeDaMesaMandaHeader', () => {
    unidade.daMesa.set('l');
    http.get('/api/v1/pagamentos/config').subscribe();
    http.post('/api/chat-ia/chat', {}).subscribe();

    const config = backend.expectOne('/api/v1/pagamentos/config');
    const chat = backend.expectOne('/api/chat-ia/chat');
    expect(config.request.headers.get('X-Unidade')).toBe('l');
    expect(chat.request.headers.get('X-Unidade')).toBe('l');
    config.flush({});
    chat.flush({});
  });

  it('naoMandaParaForaDaApi', () => {
    unidade.daMesa.set('l');
    http.get('http://localhost:3847/status').subscribe();
    const req = backend.expectOne('http://localhost:3847/status');
    expect(req.request.headers.has('X-Unidade')).toBeFalse();
    req.flush({});
  });
});
