import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Credentials, LoginResponse } from './auth.models';

export const LOGIN_URL = '/v1/api/auth/login';

@Injectable({ providedIn: 'root' })
export class AuthApi {
  private readonly http = inject(HttpClient);

  login(credentials: Credentials): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(LOGIN_URL, credentials);
  }
}
