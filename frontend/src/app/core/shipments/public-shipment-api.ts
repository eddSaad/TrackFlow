import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ShipmentStatus } from './shipment.models';

export const PUBLIC_SHIPMENT_URL = '/v1/api/shipment/public/';

/** What anybody who has the number can see. */
export interface PublicShipment {
  trackingNumber: string;
  status: ShipmentStatus;
  originCityCode: string;
  destinationCityCode: string;
  /** Null when the recipient no longer waits for the parcel. */
  expectedDeliveryDate: string | null;
}

@Injectable({ providedIn: 'root' })
export class PublicShipmentApi {
  private readonly http = inject(HttpClient);

  find(trackingNumber: string): Observable<PublicShipment> {
    return this.http.get<PublicShipment>(PUBLIC_SHIPMENT_URL + encodeURIComponent(trackingNumber));
  }
}
