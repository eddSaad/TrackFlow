import { Injectable, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { interval, map, startWith, switchMap, takeWhile } from 'rxjs';

const DELAY_MS = 60_000;

/** Time before the backend accepts to send another code. Provided by each page that sends codes. */
@Injectable()
export class CodeDelay {
  private readonly availableAt = signal(0);

  readonly secondsLeft = toSignal(
    toObservable(this.availableAt).pipe(
      switchMap((availableAt) =>
        interval(1000).pipe(
          startWith(0),
          map(() => secondsUntil(availableAt)),
          takeWhile((seconds) => seconds > 0, true),
        ),
      ),
      takeUntilDestroyed(),
    ),
    { initialValue: 0 },
  );

  /** To call when a code was sent. */
  start(): void {
    this.availableAt.set(Date.now() + DELAY_MS);
  }

  // Not the signal: it can be late by one second.
  isRunning(): boolean {
    return secondsUntil(this.availableAt()) > 0;
  }
}

function secondsUntil(time: number): number {
  return Math.max(0, Math.ceil((time - Date.now()) / 1000));
}
