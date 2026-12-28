import { Component, inject, linkedSignal, output, signal } from '@angular/core';
import { email, form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { requiredText } from '../../../../shared/forms/text-rules';
import { ErrorNotice } from '../../../../shared/ui/notice/error-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { CodeRequests } from '../code-requests';

@Component({
  selector: 'app-email-step',
  imports: [ErrorNotice, FormRoot, TextField, TranslocoDirective],
  templateUrl: './email-step.html',
  styleUrl: '../../step.scss',
})
export class EmailStep {
  private readonly requests = inject(CodeRequests);

  readonly sent = output();

  protected readonly error = signal<ApiError | null>(null);
  private readonly model = linkedSignal(() => ({ email: this.requests.email() }));
  protected readonly emailForm = form(
    this.model,
    (path) => {
      requiredText(path.email, 255);
      email(path.email);
    },
    {
      submission: {
        action: () => this.send(),
        onInvalid: (field) => field.email().focusBoundControl(),
      },
    },
  );

  private async send(): Promise<void> {
    this.error.set(null);
    try {
      await firstValueFrom(this.requests.request(this.model().email.trim()));
      this.sent.emit();
    } catch (error) {
      this.error.set(toApiError(error));
    }
  }
}
