import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { NewShipment, Shipment, ShipmentStatus } from './shipment.models';

const BASE_URL = '/v1/api/shipment/agent';

@Injectable({ providedIn: 'root' })
export class ShipmentApi {
  private readonly http = inject(HttpClient);

  create(shipment: NewShipment): Observable<Shipment> {
    return this.http.post<Shipment>(`${BASE_URL}/add-shipment`, shipment);
  }

  find(trackingNumber: string): Observable<Shipment> {
    return this.http.get<Shipment>(`${BASE_URL}/${encodeURIComponent(trackingNumber)}`);
  }

  updateStatus(trackingNumber: string, status: ShipmentStatus): Observable<Shipment> {
    return this.http.patch<Shipment>(`${BASE_URL}/updateStatus`, { trackingNumber, status });
  }
}
