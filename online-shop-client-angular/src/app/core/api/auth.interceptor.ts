import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { AppConfig } from '../config/app-config';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const config = inject(AppConfig);
  const auth = inject(AuthService);

  const toBackend = request.url.startsWith(`${config.apiUrl}/`) || request.url.startsWith(`${config.aiUrl}/`);
  if (!toBackend) {
    return next(request);
  }

  return from(auth.getToken()).pipe(
    switchMap((token) =>
      next(token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request),
    ),
  );
};
