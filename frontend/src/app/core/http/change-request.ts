import { HttpErrorResponse } from '@angular/common/http';
import { DestroyRef, inject, Injectable, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiError, toApiError } from './api-error';
import { expectedAmountOf } from './expected-amount';
import { untilDestroyed } from './until-destroyed';

export interface ChangeFailure {
  error: ApiError;
  /** Parcels that were refused. Nothing was saved for the others either. */
  refusedParcels: string[];
  /** Ids of the home collections that were refused. */
  refusedCollections: string[];
  /** Right amount, when the cash was refused. */
  expectedAmount: number | null;
}

/** Sends one change at a time, and keeps the reason of the last failure. Provided by each component. */
@Injectable()
export class ChangeRequest {
  private readonly destroyRef = inject(DestroyRef);

  readonly busy = signal(false);
  readonly failure = signal<ChangeFailure | null>(null);

  async send<T>(request: Observable<T>, done: (result: T) => void): Promise<void> {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.failure.set(null);
    try {
      const result = await untilDestroyed(request, this.destroyRef);
      if (result !== undefined) {
        done(result);
      }
    } catch (error) {
      this.failure.set({
        error: toApiError(error),
        refusedParcels: refusedOf(error, 'trackingNumbers'),
        refusedCollections: refusedOf(error, 'collectionIds'),
        expectedAmount: expectedAmountOf(error),
      });
    } finally {
      this.busy.set(false);
    }
  }
}

function refusedOf(error: unknown, list: 'trackingNumbers' | 'collectionIds'): string[] {
  const body: unknown = error instanceof HttpErrorResponse ? error.error : null;
  if (typeof body !== 'object' || body === null || !(list in body)) {
    return [];
  }
  const refused = (body as Record<string, unknown>)[list];
  return Array.isArray(refused) ? refused.filter((item) => typeof item === 'string') : [];
}
