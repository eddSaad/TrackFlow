import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AgencyCollections, Collection, NewCollection, VisitTime } from './collection.models';

const BASE_URL = '/v1/api/shipment/agent/collections';

/** Home collections of the agency of the logged-in agent. */
@Injectable({ providedIn: 'root' })
export class AgentCollectionApi {
  private readonly http = inject(HttpClient);

  collections(): Observable<AgencyCollections> {
    return this.http.get<AgencyCollections>(BASE_URL);
  }

  create(collection: NewCollection): Observable<Collection> {
    return this.http.post<Collection>(BASE_URL, collection);
  }

  /** After a missed visit. */
  planVisit(id: string, visit: VisitTime): Observable<Collection> {
    return this.http.put<Collection>(`${BASE_URL}/${encodeURIComponent(id)}/visit`, visit);
  }

  cancel(id: string): Observable<Collection> {
    return this.http.post<Collection>(`${BASE_URL}/${encodeURIComponent(id)}/cancel`, null);
  }
}
