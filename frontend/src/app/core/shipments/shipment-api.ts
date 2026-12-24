import { HttpClient, HttpStatusCode } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { CreationResult, NewShipment, Quote, QuoteRequest, Shipment } from './shipment.models';

const BASE_URL = '/v1/api/shipment/agent';

@Injectable({ providedIn: 'root' })
export class ShipmentApi {
  private readonly http = inject(HttpClient);

  /** Saves nothing. */
  quote(request: QuoteRequest): Observable<Quote> {
    return this.http.post<Quote>(`${BASE_URL}/quote`, request);
  }

  create(shipment: NewShipment): Observable<CreationResult> {
    return this.http.post<Shipment>(BASE_URL, shipment, { observe: 'response' }).pipe(
      map(({ body, status }) => ({
        shipment: body!,
        alreadyRegistered: status === HttpStatusCode.Ok,
      })),
    );
  }

  find(trackingNumber: string): Observable<Shipment> {
    return this.http.get<Shipment>(shipmentUrl(trackingNumber));
  }

  cancel(trackingNumber: string): Observable<Shipment> {
    return this.http.post<Shipment>(`${shipmentUrl(trackingNumber)}/cancel`, null);
  }
}

function shipmentUrl(trackingNumber: string): string {
  return `${BASE_URL}/${encodeURIComponent(trackingNumber)}`;
}
