import { computed, inject, Injectable, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { interval, map, Observable, of, startWith, switchMap, takeWhile, tap } from 'rxjs';
import { AuthApi } from '../../../core/auth/auth-api';

const DELAY_MS = 60_000;

/**
 * Codes asked on the password page.
 * The backend silently ignores a second request within 60 seconds, so the page never sends one.
 */
@Injectable()
export class CodeRequests {
  private readonly authApi = inject(AuthApi);
  private readonly last = signal<{ email: string; availableAt: number } | null>(null);

  readonly email = computed(() => this.last()?.email ?? '');

  /** Seconds before a new code can be asked for this email. */
  readonly secondsLeft = toSignal(
    toObservable(this.last).pipe(
      switchMap((last) =>
        last
          ? interval(1000).pipe(
              startWith(0),
              map(() => secondsUntil(last.availableAt)),
              takeWhile((seconds) => seconds > 0, true),
            )
          : of(0),
      ),
      takeUntilDestroyed(),
    ),
    { initialValue: 0 },
  );

  request(email: string): Observable<void> {
    const last = this.last();
    if (last?.email.toLowerCase() === email.toLowerCase() && secondsUntil(last.availableAt) > 0) {
      return of(undefined); // the code sent a moment ago still works
    }
    return this.authApi
      .requestPasswordCode(email)
      .pipe(tap(() => this.last.set({ email, availableAt: Date.now() + DELAY_MS })));
  }
}

function secondsUntil(time: number): number {
  return Math.max(0, Math.ceil((time - Date.now()) / 1000));
}
