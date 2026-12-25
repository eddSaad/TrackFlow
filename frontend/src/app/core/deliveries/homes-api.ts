import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DriverParcels, HomeReturns, Homes } from './homes.models';

const BASE_URL = '/v1/api/shipment/dispatch/homes';

/** Home deliveries of the city of the logged-in dispatcher. */
@Injectable({ providedIn: 'root' })
export class HomesApi {
  private readonly http = inject(HttpClient);

  homes(): Observable<Homes> {
    return this.http.get<Homes>(BASE_URL);
  }

  give(parcels: DriverParcels): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/give`, parcels);
  }

  correctAddress(trackingNumber: string, streetAddress: string): Observable<void> {
    return this.http.put<void>(`${BASE_URL}/${encodeURIComponent(trackingNumber)}/address`, {
      streetAddress,
    });
  }

  returns(): Observable<HomeReturns[]> {
    return this.http.get<HomeReturns[]>(`${BASE_URL}/returns`);
  }

  /** The parcels are back at the warehouse. */
  confirmReturns(parcels: DriverParcels): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/returns`, parcels);
  }
}
