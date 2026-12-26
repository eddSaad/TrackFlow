import { HttpClient, HttpStatusCode } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { Call, NewCall } from './call.models';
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

  /** The refund is the one that the agent saw. The backend refuses it if it is no longer right. */
  cancel(trackingNumber: string, refund: number | null): Observable<Shipment> {
    return this.act(trackingNumber, 'cancel', { refund });
  }

  /** The recipient takes the parcel. */
  handOver(trackingNumber: string): Observable<Shipment> {
    return this.act(trackingNumber, 'hand-over');
  }

  /** The parcel starts its way back to the origin agency. */
  sendBack(trackingNumber: string): Observable<Shipment> {
    return this.act(trackingNumber, 'send-back');
  }

  /** The sender takes the parcel, and the amount of the settlement is paid. The status does not change. */
  giveBack(trackingNumber: string, amount: number | null): Observable<Shipment> {
    return this.act(trackingNumber, 'give-back', { amount });
  }

  /** Calls to the recipient, oldest first. */
  calls(trackingNumber: string): Observable<Call[]> {
    return this.http.get<Call[]>(`${shipmentUrl(trackingNumber)}/calls`);
  }

  addCall(trackingNumber: string, call: NewCall): Observable<Call> {
    return this.http.post<Call>(`${shipmentUrl(trackingNumber)}/calls`, call);
  }

  private act(
    trackingNumber: string,
    action: string,
    body: object | null = null,
  ): Observable<Shipment> {
    return this.http.post<Shipment>(`${shipmentUrl(trackingNumber)}/${action}`, body);
  }
}

function shipmentUrl(trackingNumber: string): string {
  return `${BASE_URL}/${encodeURIComponent(trackingNumber)}`;
}
