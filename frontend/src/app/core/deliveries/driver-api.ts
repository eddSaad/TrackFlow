import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { FailureReason } from '../shipments/delivery.models';
import { Delivered, DriverDeliveries, DriverTransport, FailedParcel } from './driver.models';

const BASE_URL = '/v1/api/shipment/driver';
const DELIVERIES_URL = `${BASE_URL}/deliveries`;

/** Work of the logged-in driver. */
@Injectable({ providedIn: 'root' })
export class DriverApi {
  private readonly http = inject(HttpClient);

  deliveries(): Observable<DriverDeliveries> {
    return this.http.get<DriverDeliveries>(DELIVERIES_URL);
  }

  /** The driver puts the parcels on the vehicle. */
  take(trackingNumbers: string[]): Observable<void> {
    return this.http.post<void>(`${DELIVERIES_URL}/take`, { trackingNumbers });
  }

  deliver(trackingNumber: string, delivered: Delivered): Observable<void> {
    return this.http.post<void>(`${parcelUrl(trackingNumber)}/delivered`, delivered);
  }

  fail(trackingNumber: string, reason: FailureReason): Observable<FailedParcel> {
    return this.http.post<FailedParcel>(`${parcelUrl(trackingNumber)}/failed`, { reason });
  }

  /** Null (204) while the dispatcher has not sent the driver. */
  transport(): Observable<DriverTransport | null> {
    return this.http.get<DriverTransport | null>(`${BASE_URL}/transport`);
  }
}

function parcelUrl(trackingNumber: string): string {
  return `${DELIVERIES_URL}/${encodeURIComponent(trackingNumber)}`;
}
