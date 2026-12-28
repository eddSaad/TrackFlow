import { inject, Injectable, signal } from '@angular/core';
import { Observable, of, tap } from 'rxjs';
import { AuthApi } from '../../../core/auth/auth-api';
import { CodeDelay } from '../code-delay';

/**
 * Codes asked on the password page.
 * The backend silently ignores a second request within 60 seconds, so the page never sends one.
 */
@Injectable()
export class CodeRequests {
  private readonly authApi = inject(AuthApi);
  private readonly delay = inject(CodeDelay);
  private readonly lastEmail = signal('');

  readonly email = this.lastEmail.asReadonly();

  request(email: string): Observable<void> {
    if (this.email().toLowerCase() === email.toLowerCase() && this.delay.isRunning()) {
      return of(undefined); // the code sent a moment ago still works
    }
    return this.authApi.requestPasswordCode(email).pipe(
      tap(() => {
        this.lastEmail.set(email);
        this.delay.start();
      }),
    );
  }
}
