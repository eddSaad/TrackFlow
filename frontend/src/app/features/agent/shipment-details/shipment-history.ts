import { DestroyRef, inject, Injectable, signal } from '@angular/core';
import {
  catchError,
  concat,
  concatMap,
  EMPTY,
  finalize,
  map,
  Observable,
  of,
  Subscription,
  switchMap,
  take,
  takeWhile,
  timer,
} from 'rxjs';
import { ShipmentStatus, TrackingEvent } from '../../../core/shipments/shipment.models';
import { TrackingApi } from '../../../core/shipments/tracking-api';

export type HistoryState =
  { step: 'loading' } | { step: 'failed' } | { step: 'ready'; events: TrackingEvent[] };

const POLLING_INTERVAL_MS = 2000;
const POLLING_ATTEMPTS = 5;

/** History of one details page. Provided by that page, so polling stops when the page closes. */
@Injectable()
export class ShipmentHistory {
  private readonly trackingApi = inject(TrackingApi);
  private readonly current = signal<HistoryState>({ step: 'loading' });
  private readonly following = signal(false);
  private subscription = Subscription.EMPTY;

  readonly state = this.current.asReadonly();
  /** True while another answer can still come without the user. */
  readonly waiting = this.following.asReadonly();

  constructor() {
    inject(DestroyRef).onDestroy(() => this.subscription.unsubscribe());
  }

  /** Loads the history, then waits for the event of the current status if it is not there yet. */
  load(trackingNumber: string, currentStatus: Observable<ShipmentStatus>): void {
    this.current.set({ step: 'loading' });
    this.follow(
      this.fetch(trackingNumber).pipe(
        switchMap((state) =>
          concat(
            of(state),
            state.step === 'failed'
              ? EMPTY
              : currentStatus.pipe(
                  take(1),
                  switchMap((status) =>
                    hasReached(state, status) ? EMPTY : this.poll(trackingNumber, status),
                  ),
                ),
          ),
        ),
      ),
    );
  }

  waitForStatus(trackingNumber: string, status: ShipmentStatus): void {
    this.follow(this.poll(trackingNumber, status));
  }

  /** The event comes through Kafka, a few seconds after the change: reload until it is there. */
  private poll(trackingNumber: string, status: ShipmentStatus): Observable<HistoryState> {
    return timer(POLLING_INTERVAL_MS, POLLING_INTERVAL_MS).pipe(
      take(POLLING_ATTEMPTS),
      concatMap(() => this.fetch(trackingNumber)),
      takeWhile((state) => !hasReached(state, status), true),
    );
  }

  /** Replaces what was followed before, so that two waits never run together. */
  private follow(states: Observable<HistoryState>): void {
    this.subscription.unsubscribe();
    this.following.set(true);
    this.subscription = states
      .pipe(finalize(() => this.following.set(false)))
      .subscribe((state) => this.current.set(state));
  }

  private fetch(trackingNumber: string): Observable<HistoryState> {
    return this.trackingApi.history(trackingNumber).pipe(
      map((events): HistoryState => ({ step: 'ready', events })),
      catchError(() => of<HistoryState>({ step: 'failed' })),
    );
  }
}

function hasReached(state: HistoryState, status: ShipmentStatus): boolean {
  return state.step === 'ready' && state.events.at(-1)?.newStatus === status;
}
