import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { toQuery } from '../http/query';
import { CashDay } from './cash.models';

@Injectable({ providedIn: 'root' })
export class CashApi {
  private readonly http = inject(HttpClient);

  /** Without a date, the backend answers for today. */
  day(date: string | null, onlyMine: boolean): Observable<CashDay> {
    return this.http.get<CashDay>('/v1/api/payment/agent/day', {
      params: toQuery({ date, onlyMine }),
    });
  }
}
