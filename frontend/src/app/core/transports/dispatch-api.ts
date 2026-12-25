import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Arrival, NewRound, NewTrip, Round, Trip, Trips } from './transport.models';

const BASE_URL = '/v1/api/shipment/dispatch';

/** Work of the warehouse, always for the city of the logged-in dispatcher. */
@Injectable({ providedIn: 'root' })
export class DispatchApi {
  private readonly http = inject(HttpClient);

  /** The rounds of today, in the order of their times. */
  rounds(): Observable<Round[]> {
    return this.http.get<Round[]>(`${BASE_URL}/rounds`);
  }

  startRound(round: NewRound): Observable<Round> {
    return this.http.post<Round>(`${BASE_URL}/rounds`, round);
  }

  trips(): Observable<Trips> {
    return this.http.get<Trips>(`${BASE_URL}/trips`);
  }

  startTrip(trip: NewTrip): Observable<Trip> {
    return this.http.post<Trip>(`${BASE_URL}/trips`, trip);
  }

  arrivals(): Observable<Arrival[]> {
    return this.http.get<Arrival[]>(`${BASE_URL}/arrivals`);
  }

  /** The transport is back. Its other parcels become missing. */
  confirmArrival(transportId: string, trackingNumbers: string[]): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/arrivals/${transportId}`, { trackingNumbers });
  }
}
