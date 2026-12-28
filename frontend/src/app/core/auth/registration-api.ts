import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CustomerId } from '../customers/customer.models';

export const REGISTRATION_URL = '/v1/api/auth/registration/';

export interface StartedRegistration {
  /** False for an unknown ID, and also for a customer whose account is already active. */
  customerFound: boolean;
  /** Null when no customer was found, or when the customer has no email. */
  registrationId: string | null;
  contactOptions: { channel: 'EMAIL'; masked: string }[];
}

/** Activation of the account of a customer, without a session. */
@Injectable({ providedIn: 'root' })
export class RegistrationApi {
  private readonly http = inject(HttpClient);

  start(id: CustomerId): Observable<StartedRegistration> {
    return this.http.post<StartedRegistration>(`${REGISTRATION_URL}start`, id);
  }

  /** With the right email, the backend sends the first code to it. */
  verifyEmail(registrationId: string, email: string): Observable<void> {
    const body = { registrationId, channel: 'EMAIL', value: email };
    return this.http.post<void>(`${REGISTRATION_URL}verify-contact`, body);
  }

  verifyCode(registrationId: string, code: string): Observable<void> {
    return this.http.post<void>(`${REGISTRATION_URL}verify-code`, { registrationId, code });
  }

  resendCode(registrationId: string): Observable<void> {
    return this.http.post<void>(`${REGISTRATION_URL}resend-code`, { registrationId });
  }

  complete(registrationId: string, email: string, password: string): Observable<void> {
    const body = { registrationId, email, password };
    return this.http.post<void>(`${REGISTRATION_URL}complete`, body);
  }
}

/** A wrong value and an ended session are both a 400: only the message of the backend is different. */
export function isRegistrationEnded(error: unknown): boolean {
  const body: unknown = error instanceof HttpErrorResponse ? error.error : null;
  return (
    typeof body === 'object' &&
    body !== null &&
    'message' in body &&
    body.message === 'Registration session is invalid or expired'
  );
}
