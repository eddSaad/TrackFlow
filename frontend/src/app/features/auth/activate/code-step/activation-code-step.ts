import { Component, inject, signal } from '@angular/core';
import { form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { SuccessMessage } from '../../../../shared/ui/success-message/success-message';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { codeRules } from '../../code-and-password';
import { SendAgain } from '../../send-again';
import { Activation } from '../activation';

@Component({
  selector: 'app-activation-code-step',
  imports: [
    ErrorNotice,
    FocusOnShow,
    FormRoot,
    SendAgain,
    SuccessMessage,
    TextField,
    TranslocoDirective,
  ],
  templateUrl: './activation-code-step.html',
  styleUrl: '../../step.scss',
})
export class ActivationCodeStep {
  protected readonly activation = inject(Activation);

  protected readonly codeErrors: SpecificErrors = { invalid: 'activate.code.wrong' };
  protected readonly sendErrors: SpecificErrors = { tooMany: 'activate.code.tooMany' };
  protected readonly codeError = signal<ApiError | null>(null);
  protected readonly sendError = signal<ApiError | null>(null);
  protected readonly sending = signal(false);
  protected readonly sentAgain = signal(false);

  private readonly model = signal({ code: '' });
  protected readonly codeForm = form(this.model, (path) => codeRules(path.code), {
    submission: {
      action: () => this.verify(),
      onInvalid: (field) => field.code().focusBoundControl(),
    },
  });

  protected async sendAgain(): Promise<void> {
    this.clearMessages();
    this.sending.set(true);
    try {
      if (await this.activation.sendAgain()) {
        this.codeForm.code().reset('');
        this.sentAgain.set(true);
      }
    } catch (error) {
      this.sendError.set(toApiError(error));
    } finally {
      this.sending.set(false);
    }
  }

  private async verify(): Promise<void> {
    this.clearMessages();
    try {
      await this.activation.verifyCode(this.model().code.trim());
    } catch (error) {
      this.codeError.set(toApiError(error));
    }
  }

  private clearMessages(): void {
    this.codeError.set(null);
    this.sendError.set(null);
    this.sentAgain.set(false);
  }
}
