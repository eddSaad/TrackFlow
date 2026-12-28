import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { isPublicCall } from './public-calls';
import { SessionStore } from './session-store';

const API_PREFIX = '/v1/';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(API_PREFIX) || isPublicCall(request)) {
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
      const isUnauthorized = error instanceof HttpErrorResponse && error.status === 401;
      // When several calls fail together, only the first one still finds the token.
      if (isUnauthorized && session.token() === token) {
        session.clear();
        void router.navigate(['/login'], {
          queryParams: { sessionEnded: true, returnUrl: router.url },
        });
      }
      return throwError(() => error);
    }),
  );
};
