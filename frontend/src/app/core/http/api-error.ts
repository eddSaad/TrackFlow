import { HttpErrorResponse } from '@angular/common/http';

export type ApiError = 'invalid' | 'notFound' | 'conflict' | 'unavailable' | 'unexpected';

export function toApiError(error: unknown): ApiError {
  const status = error instanceof HttpErrorResponse ? error.status : null;
  switch (status) {
    case 400:
      return 'invalid';
    case 404:
      return 'notFound';
    case 409:
      return 'conflict';
    case 503:
      return 'unavailable';
    default:
      return 'unexpected';
  }
}
