import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CashStatistics, ParcelStatistics, Period } from './statistics.models';

/** Two services answer: each one can be unavailable without the other. */
@Injectable({ providedIn: 'root' })
export class StatisticsApi {
  private readonly http = inject(HttpClient);

  parcels(period: Period): Observable<ParcelStatistics> {
    return this.http.get<ParcelStatistics>('/v1/api/shipment/admin/statistics', {
      params: { ...period },
    });
  }

  cash(period: Period): Observable<CashStatistics> {
    return this.http.get<CashStatistics>('/v1/api/payment/admin/statistics', {
      params: { ...period },
    });
  }
}
