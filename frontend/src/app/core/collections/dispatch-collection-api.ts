import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DispatchCollections, GivenVisits, ReceivedParcels } from './dispatch-collection.models';

const BASE_URL = '/v1/api/shipment/dispatch/collections';

/** Home collections of the city of the logged-in dispatcher. */
@Injectable({ providedIn: 'root' })
export class DispatchCollectionApi {
  private readonly http = inject(HttpClient);

  collections(): Observable<DispatchCollections> {
    return this.http.get<DispatchCollections>(BASE_URL);
  }

  /** Also changes the driver of a visit. */
  give(visits: GivenVisits): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/give`, visits);
  }

  /** The parcels and their cash are at the warehouse. */
  receive(parcels: ReceivedParcels): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/receive`, parcels);
  }
}
