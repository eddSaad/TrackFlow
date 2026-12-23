import { DestroyRef } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { lastValueFrom, Observable } from 'rxjs';

/** Result of a request, or undefined when the user left the page before the answer. */
export function untilDestroyed<T>(
  request: Observable<T>,
  destroyRef: DestroyRef,
): Promise<T | undefined> {
  return lastValueFrom(request.pipe(takeUntilDestroyed(destroyRef)), { defaultValue: undefined });
}
