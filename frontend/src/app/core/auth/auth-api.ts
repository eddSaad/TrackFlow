import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Credentials, LoginResponse, PasswordReset } from './auth.models';

export const LOGIN_URL = '/v1/api/auth/login';
export const PASSWORD_CODE_URL = '/v1/api/auth/password/code';
export const PASSWORD_RESET_URL = '/v1/api/auth/password/reset';

/** Called without a session, so never with a token. */
export const PUBLIC_URLS: readonly string[] = [LOGIN_URL, PASSWORD_CODE_URL, PASSWORD_RESET_URL];

@Injectable({ providedIn: 'root' })
export class AuthApi {
  private readonly http = inject(HttpClient);

  login(credentials: Credentials): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(LOGIN_URL, credentials);
  }

  /** Always succeeds, even when the email has no account. */
  requestPasswordCode(email: string): Observable<void> {
    return this.http.post<void>(PASSWORD_CODE_URL, { email });
  }

  resetPassword(reset: PasswordReset): Observable<void> {
    return this.http.post<void>(PASSWORD_RESET_URL, reset);
  }
}
