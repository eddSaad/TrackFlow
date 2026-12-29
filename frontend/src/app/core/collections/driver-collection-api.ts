import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Quote } from '../shipments/shipment.models';
import {
  Collected,
  CollectRequest,
  DriverCollections,
  FailedVisit,
  VisitFailure,
} from './driver-collection.models';

const BASE_URL = '/v1/api/shipment/driver/collections';

/** Home collections of the logged-in driver. */
@Injectable({ providedIn: 'root' })
export class DriverCollectionApi {
  private readonly http = inject(HttpClient);

  collections(): Observable<DriverCollections> {
    return this.http.get<DriverCollections>(BASE_URL);
  }

  /** Price for the real weight. Saves nothing. */
  quote(id: string, weightKg: number): Observable<Quote> {
    return this.http.post<Quote>(`${visitUrl(id)}/quote`, { weightKg });
  }

  /** Creates the shipment. The same visit collected again returns the first shipment. */
  collect(id: string, request: CollectRequest): Observable<Collected> {
    return this.http.post<Collected>(`${visitUrl(id)}/collect`, request);
  }

  fail(id: string, reason: VisitFailure): Observable<FailedVisit> {
    return this.http.post<FailedVisit>(`${visitUrl(id)}/failed`, { reason });
  }
}

function visitUrl(id: string): string {
  return `${BASE_URL}/${encodeURIComponent(id)}`;
}
