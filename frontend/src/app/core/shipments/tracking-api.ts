import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { catchError, Observable, of, throwError } from 'rxjs';
import { CustomerEvent } from './customer-shipment.models';
import { TrackingEvent } from './shipment.models';

const BASE_URL = '/v1/api/tracking';

/** Histories, with the oldest event first. */
@Injectable({ providedIn: 'root' })
export class TrackingApi {
  private readonly http = inject(HttpClient);

  history(trackingNumber: string): Observable<TrackingEvent[]> {
    return this.load('agent', trackingNumber);
  }

  customerHistory(trackingNumber: string): Observable<CustomerEvent[]> {
    return this.load('customer', trackingNumber);
  }

  /** A 404 means that no event has arrived from Kafka yet. */
  private load<T>(reader: 'agent' | 'customer', trackingNumber: string): Observable<T[]> {
    return this.http
      .get<T[]>(`${BASE_URL}/${reader}/shipment-historique/${encodeURIComponent(trackingNumber)}`)
      .pipe(
        catchError((error: unknown) =>
          error instanceof HttpErrorResponse && error.status === 404
            ? of([])
            : throwError(() => error),
        ),
      );
  }
}
