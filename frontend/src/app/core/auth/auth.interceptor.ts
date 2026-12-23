import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { PUBLIC_URLS } from './auth-api';
import { SessionStore } from './session-store';

const API_PREFIX = '/v1/';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(API_PREFIX) || PUBLIC_URLS.includes(request.url)) {
    return next(request);
  }

  const session = inject(SessionStore);
  const router = inject(Router);
  const token = session.token();
  const outgoing = token
    ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : request;

  return next(outgoing).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        session.clear();
        void router.navigate(['/login'], { queryParams: { sessionEnded: true } });
      }
      return throwError(() => error);
    }),
  );
};
