import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

// Only the same-origin Gateway proxy receives the access token.
export const gatewayInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/gateway/')) return next(request);
  const auth = inject(AuthService);
  const router = inject(Router);
  return from(auth.refresh()).pipe(
    switchMap(token => next(token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request)),
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        auth.endLocalSession();
        void router.navigate(['/login'], { queryParams: { expired: '1' } });
      }
      if (error.status === 403) void router.navigate(['/forbidden']);
      return throwError(() => error);
    })
  );
};
