import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { toQuery } from '../http/query';
import {
  Driver,
  DriverType,
  NewStaffMember,
  StaffFilter,
  StaffMember,
  StaffPage,
  StaffUpdate,
} from './staff.models';

const BASE_URL = '/v1/api/staff';
const PAGE_SIZE = 20;

@Injectable({ providedIn: 'root' })
export class StaffApi {
  private readonly http = inject(HttpClient);

  /** The first page is 0. */
  search(filter: StaffFilter, page: number, size = PAGE_SIZE): Observable<StaffPage> {
    return this.http.get<StaffPage>(BASE_URL, { params: toQuery({ ...filter, page, size }) });
  }

  countActiveAgents(agencyId: string): Observable<number> {
    return this.search({ role: 'AGENT', agencyId, cityCode: '', active: true }, 0, 1).pipe(
      map((page) => page.totalElements),
    );
  }

  /** For a dispatcher: the active drivers of his city, also those who are on the road. Null for every type. */
  drivers(type: DriverType | null): Observable<Driver[]> {
    return this.http.get<Driver[]>(`${BASE_URL}/drivers`, { params: toQuery({ type }) });
  }

  create(member: NewStaffMember): Observable<StaffMember> {
    return this.http.post<StaffMember>(BASE_URL, member);
  }

  update(id: string, update: StaffUpdate): Observable<StaffMember> {
    return this.http.put<StaffMember>(`${BASE_URL}/${id}`, update);
  }

  setActive(id: string, active: boolean): Observable<StaffMember> {
    return this.http.patch<StaffMember>(`${BASE_URL}/${id}/active`, { active });
  }

  sendInvitation(id: string): Observable<void> {
    return this.http.post<void>(`${BASE_URL}/${id}/invitation`, null);
  }
}
