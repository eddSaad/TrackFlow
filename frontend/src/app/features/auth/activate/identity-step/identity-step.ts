import { Component, computed, inject, signal } from '@angular/core';
import { form, FormRoot } from '@angular/forms/signals';
import { RouterLink } from '@angular/router';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { CustomerId } from '../../../../core/customers/customer.models';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { LanguageService } from '../../../../core/i18n/language.service';
import { ID_TYPES } from '../../../../core/shipments/shipment.models';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { requiredText } from '../../../../shared/forms/text-rules';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../shared/ui/notice/notice';
import { SelectField } from '../../../../shared/ui/select-field/select-field';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { Activation, IdentityProblem } from '../activation';

@Component({
  selector: 'app-identity-step',
  imports: [
    ErrorNotice,
    FocusOnShow,
    FormRoot,
    Notice,
    RouterLink,
    SelectField,
    TextField,
    TranslocoDirective,
  ],
  templateUrl: './identity-step.html',
  styleUrl: '../../step.scss',
})
export class IdentityStep {
  private readonly transloco = inject(TranslocoService);
  private readonly language = inject(LanguageService).current;
  protected readonly activation = inject(Activation);

  protected readonly errors: SpecificErrors = { tooMany: 'activate.tooManyActivations' };
  protected readonly problem = signal<IdentityProblem | null>(null);
  protected readonly error = signal<ApiError | null>(null);
  protected readonly idTypes = computed(() =>
    ID_TYPES.map((value) => ({
      value,
      label: this.transloco.translate<string>(`idTypes.${value}`, {}, this.language()),
    })),
  );

  private readonly model = signal<CustomerId>({ idType: 'CIN', idNumber: '' });
  protected readonly identityForm = form(this.model, (path) => requiredText(path.idNumber, 30), {
    submission: {
      action: () => this.start(),
      onInvalid: (field) => field.idNumber().focusBoundControl(),
    },
  });

  private async start(): Promise<void> {
    this.problem.set(null);
    this.error.set(null);
    const { idType, idNumber } = this.model();
    try {
      this.problem.set(await this.activation.start({ idType, idNumber: idNumber.trim() }));
    } catch (error) {
      this.error.set(toApiError(error));
    }
  }
}
