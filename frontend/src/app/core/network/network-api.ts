import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { toQuery } from '../http/query';
import { Agency, AgencyFilter, AgencyUpdate, City, NewAgency, Region } from './network.models';

const BASE_URL = '/v1/api/network';
export const CITIES_URL = `${BASE_URL}/cities`;
const AGENCIES_URL = `${BASE_URL}/agencies`;
const ADMIN_AGENCIES_URL = `${BASE_URL}/admin/agencies`;

@Injectable({ providedIn: 'root' })
export class NetworkApi {
  private readonly http = inject(HttpClient);

  regions(): Observable<Region[]> {
    return this.http.get<Region[]>(`${BASE_URL}/regions`);
  }

  cities(): Observable<City[]> {
    return this.http.get<City[]>(CITIES_URL);
  }

  activeAgencies(city: string): Observable<Agency[]> {
    return this.http.get<Agency[]>(AGENCIES_URL, { params: { city } });
  }

  /** Also finds a deactivated agency. */
  agency(id: string): Observable<Agency> {
    return this.http.get<Agency>(`${AGENCIES_URL}/${encodeURIComponent(id)}`);
  }

  /** Every agency, for the administrators. */
  agencies(filter: AgencyFilter = { city: '', active: null }): Observable<Agency[]> {
    return this.http.get<Agency[]>(ADMIN_AGENCIES_URL, { params: toQuery({ ...filter }) });
  }

  createAgency(agency: NewAgency): Observable<Agency> {
    return this.http.post<Agency>(ADMIN_AGENCIES_URL, agency);
  }

  updateAgency(id: string, update: AgencyUpdate): Observable<Agency> {
    return this.http.put<Agency>(`${ADMIN_AGENCIES_URL}/${id}`, update);
  }

  setAgencyActive(id: string, active: boolean): Observable<Agency> {
    return this.http.patch<Agency>(`${ADMIN_AGENCIES_URL}/${id}/active`, { active });
  }
}
