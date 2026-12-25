import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Desk } from './desk.models';

const BASE_URL = '/v1/api/shipment/agent/desk';

/** Work of the agency of the logged-in agent. */
@Injectable({ providedIn: 'root' })
export class DeskApi {
  private readonly http = inject(HttpClient);

  get(): Observable<Desk> {
    return this.http.get<Desk>(BASE_URL);
  }

  give(roundId: string, trackingNumbers: string[]): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/give`, { roundId, trackingNumbers });
  }

  receive(trackingNumbers: string[]): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/receive`, { trackingNumbers });
  }
}
