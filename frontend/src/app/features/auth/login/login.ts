import { booleanAttribute, Component, inject, input, signal } from '@angular/core';
import { email, form, FormField, FormRoot, required } from '@angular/forms/signals';
import { Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../../../core/auth/auth-api';
import { Credentials } from '../../../core/auth/auth.models';
import { pageAfterLogin } from '../../../core/auth/return-url';
import { SessionStore } from '../../../core/auth/session-store';
import { LanguageSwitcher } from '../../../shared/ui/language-switcher/language-switcher';
import { LoginError, toLoginError } from './login-error';
import { LoginShowcase } from './login-showcase/login-showcase';

@Component({
  selector: 'app-login',
  imports: [FormField, FormRoot, LanguageSwitcher, LoginShowcase, RouterLink, TranslocoDirective],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login {
  private readonly authApi = inject(AuthApi);
  private readonly session = inject(SessionStore);
  private readonly router = inject(Router);

  /** Bound to the query parameter set by the interceptor after a 401. */
  readonly sessionEnded = input(false, { transform: booleanAttribute });

  /** Page that asked for the login, also bound to its query parameter. */
  readonly returnUrl = input<string>();

  protected readonly serverError = signal<LoginError | null>(null);
  protected readonly passwordVisible = signal(false);

  private readonly credentials = signal<Credentials>({ email: '', password: '' });
  protected readonly loginForm = form(
    this.credentials,
    (path) => {
      required(path.email);
      email(path.email);
      required(path.password);
    },
    {
      submission: {
        action: () => this.logIn(),
        onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  protected togglePassword(): void {
    this.passwordVisible.update((visible) => !visible);
  }

  private async logIn(): Promise<void> {
    this.serverError.set(null);
    try {
      const { accessToken } = await firstValueFrom(this.authApi.login(this.credentials()));
      this.session.start(accessToken);
      const role = this.session.role();
      if (role) {
        await this.router.navigateByUrl(pageAfterLogin(role, this.returnUrl()));
      } else {
        this.serverError.set('unexpected');
      }
    } catch (error) {
      this.serverError.set(toLoginError(error));
    }
  }
}
