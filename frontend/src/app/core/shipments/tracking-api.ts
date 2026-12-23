import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { catchError, Observable, of, throwError } from 'rxjs';
import { TrackingEvent } from './shipment.models';

const BASE_URL = '/v1/api/tracking/agent/shipment-historique';

@Injectable({ providedIn: 'root' })
export class TrackingApi {
  private readonly http = inject(HttpClient);

  /** Oldest event first. A 404 means that no event has arrived from Kafka yet. */
  history(trackingNumber: string): Observable<TrackingEvent[]> {
    return this.http
      .get<TrackingEvent[]>(`${BASE_URL}/${encodeURIComponent(trackingNumber)}`)
      .pipe(
        catchError((error: unknown) =>
          error instanceof HttpErrorResponse && error.status === 404
            ? of([])
            : throwError(() => error),
        ),
      );
  }
}
