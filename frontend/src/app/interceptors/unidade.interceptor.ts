import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { UnidadeService } from '../services/unidade.service';

export const unidadeInterceptor: HttpInterceptorFn = (req, next) => {
  const unidade = inject(UnidadeService).daMesa();
  if (unidade !== null && req.url.startsWith('/api/')) {
    return next(req.clone({ setHeaders: { 'X-Unidade': unidade } }));
  }
  return next(req);
};
