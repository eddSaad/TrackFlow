import { HttpErrorResponse } from '@angular/common/http';

export type ApiError =
  'invalid' | 'forbidden' | 'notFound' | 'conflict' | 'tooMany' | 'unavailable' | 'unexpected';

export function toApiError(error: unknown): ApiError {
  const status = error instanceof HttpErrorResponse ? error.status : null;
  switch (status) {
    case 400:
      return 'invalid';
    case 403:
      return 'forbidden';
    case 404:
      return 'notFound';
    case 409:
      return 'conflict';
    case 429:
      return 'tooMany';
    case 0: // no answer
    case 503:
    case 504:
      return 'unavailable';
    default:
      return 'unexpected';
  }
}
