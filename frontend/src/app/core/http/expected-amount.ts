import { HttpErrorResponse } from '@angular/common/http';

/** Right amount after a 409 on the cash. Null for every other error, also the other 409. */
export function expectedAmountOf(error: unknown): number | null {
  const body: unknown = error instanceof HttpErrorResponse ? error.error : null;
  if (typeof body !== 'object' || body === null || !('expectedAmount' in body)) {
    return null;
  }
  return typeof body.expectedAmount === 'number' ? body.expectedAmount : null;
}
