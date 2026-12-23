import { DestroyRef, inject, Injectable, signal } from '@angular/core';
import {
  catchError,
  concatMap,
  map,
  Observable,
  of,
  Subscription,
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
  private subscription = Subscription.EMPTY;

  readonly state = this.current.asReadonly();

  constructor() {
    inject(DestroyRef).onDestroy(() => this.subscription.unsubscribe());
  }

  load(trackingNumber: string): void {
    this.current.set({ step: 'loading' });
    this.follow(this.fetch(trackingNumber));
  }

  /** The event comes through Kafka, a few seconds after the change: reload until it is there. */
  waitForStatus(trackingNumber: string, status: ShipmentStatus): void {
    this.follow(
      timer(POLLING_INTERVAL_MS, POLLING_INTERVAL_MS).pipe(
        take(POLLING_ATTEMPTS),
        concatMap(() => this.fetch(trackingNumber)),
        takeWhile((state) => !hasReached(state, status), true),
      ),
    );
  }

  private follow(states: Observable<HistoryState>): void {
    this.subscription.unsubscribe();
    this.subscription = states.subscribe((state) => this.current.set(state));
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
