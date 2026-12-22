import { HttpErrorResponse } from '@angular/common/http';

export type LoginError = 'badCredentials' | 'unavailable' | 'unexpected';

export function toLoginError(error: unknown): LoginError {
  const status = error instanceof HttpErrorResponse ? error.status : null;
  switch (status) {
    case 400:
    case 401:
      return 'badCredentials';
    case 503:
      return 'unavailable';
    default:
      return 'unexpected';
  }
}
