import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CustomerShipment, SentShipments, ShipmentGroup } from './customer-shipment.models';

const BASE_URL = '/v1/api/shipment/client';
const PAGE_SIZE = 20;

/** Shipments of the customer who is logged in. */
@Injectable({ providedIn: 'root' })
export class CustomerShipmentApi {
  private readonly http = inject(HttpClient);

  /** The first page is 0. */
  search(group: ShipmentGroup, page: number): Observable<SentShipments> {
    return this.http.get<SentShipments>(BASE_URL, { params: { group, page, size: PAGE_SIZE } });
  }

  find(trackingNumber: string): Observable<CustomerShipment> {
    return this.http.get<CustomerShipment>(`${BASE_URL}/${encodeURIComponent(trackingNumber)}`);
  }
}
