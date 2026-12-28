import { Component, DestroyRef, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { finalize, firstValueFrom } from 'rxjs';
import { AuthApi } from '../../../../core/auth/auth-api';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { SuccessMessage } from '../../../../shared/ui/success-message/success-message';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { codeRules, newPasswordRules } from '../../code-and-password';
import { SendAgain } from '../../send-again';
import { CodeRequests } from '../code-requests';

@Component({
  selector: 'app-code-step',
  imports: [
    ErrorNotice,
    FocusOnShow,
    FormRoot,
    SendAgain,
    SuccessMessage,
    TextField,
    TranslocoDirective,
  ],
  templateUrl: './code-step.html',
  styleUrl: '../../step.scss',
})
export class CodeStep {
  private readonly authApi = inject(AuthApi);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly requests = inject(CodeRequests);

  readonly saved = output();
  readonly changeEmail = output();

  protected readonly resetErrors: SpecificErrors = { invalid: 'setPassword.refused' };
  protected readonly resetError = signal<ApiError | null>(null);
  protected readonly sendError = signal<ApiError | null>(null);
  protected readonly sending = signal(false);
  protected readonly sentAgain = signal(false);

  private readonly model = signal({ code: '', newPassword: '' });
  protected readonly passwordForm = form(
    this.model,
    (path) => {
      codeRules(path.code);
      newPasswordRules(path.newPassword);
    },
    {
      submission: {
        action: () => this.save(),
        onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  protected sendAgain(): void {
    if (this.sending()) {
      return;
    }
    this.sending.set(true);
    this.sentAgain.set(false);
    this.sendError.set(null);
    this.resetError.set(null);
    this.requests
      .request(this.requests.email())
      .pipe(
        finalize(() => this.sending.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.passwordForm.code().reset('');
          this.sentAgain.set(true);
        },
        error: (error: unknown) => this.sendError.set(toApiError(error)),
      });
  }

  private async save(): Promise<void> {
    this.resetError.set(null);
    this.sentAgain.set(false);
    const { code, newPassword } = this.model();
    try {
      await firstValueFrom(
        this.authApi.resetPassword({
          email: this.requests.email(),
          code: code.trim(),
          newPassword,
        }),
      );
      this.saved.emit();
    } catch (error) {
      this.resetError.set(toApiError(error));
    }
  }
}
