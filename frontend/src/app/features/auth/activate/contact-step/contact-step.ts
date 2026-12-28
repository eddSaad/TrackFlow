import { Component, inject, signal } from '@angular/core';
import { email, form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { requiredText } from '../../../../shared/forms/text-rules';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { Activation } from '../activation';

/** The customer proves to know the whole email before a code is sent to it. */
@Component({
  selector: 'app-contact-step',
  imports: [ErrorNotice, FocusOnShow, FormRoot, TextField, TranslocoDirective],
  templateUrl: './contact-step.html',
  styleUrl: '../../step.scss',
})
export class ContactStep {
  protected readonly activation = inject(Activation);

  protected readonly errors: SpecificErrors = { invalid: 'activate.contact.wrong' };
  protected readonly error = signal<ApiError | null>(null);
  private readonly model = signal({ email: '' });
  protected readonly contactForm = form(
    this.model,
    (path) => {
      requiredText(path.email, 255);
      email(path.email);
    },
    {
      submission: {
        action: () => this.verify(),
        onInvalid: (field) => field.email().focusBoundControl(),
      },
    },
  );

  private async verify(): Promise<void> {
    this.error.set(null);
    try {
      await this.activation.verifyEmail(this.model().email.trim());
    } catch (error) {
      this.error.set(toApiError(error));
    }
  }
}
