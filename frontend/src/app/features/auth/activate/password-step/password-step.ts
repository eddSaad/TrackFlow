import { Component, inject, signal } from '@angular/core';
import { form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { newPasswordRules } from '../../code-and-password';
import { Activation } from '../activation';

@Component({
  selector: 'app-password-step',
  imports: [ErrorNotice, FocusOnShow, FormRoot, TextField, TranslocoDirective],
  templateUrl: './password-step.html',
  styleUrl: '../../step.scss',
})
export class PasswordStep {
  private readonly activation = inject(Activation);

  protected readonly errors: SpecificErrors = { conflict: 'activate.password.emailInUse' };
  protected readonly error = signal<ApiError | null>(null);
  private readonly model = signal({ newPassword: '' });
  protected readonly passwordForm = form(this.model, (path) => newPasswordRules(path.newPassword), {
    submission: {
      action: () => this.save(),
      onInvalid: (field) => field.newPassword().focusBoundControl(),
    },
  });

  private async save(): Promise<void> {
    this.error.set(null);
    try {
      await this.activation.complete(this.model().newPassword);
    } catch (error) {
      this.error.set(toApiError(error));
    }
  }
}
