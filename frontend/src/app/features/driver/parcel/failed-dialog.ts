import { Component, computed, inject, input, output, signal } from '@angular/core';
import { form, FormRoot, required, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { outcomeOf } from '../../../core/deliveries/after-failure';
import { DriverApi } from '../../../core/deliveries/driver-api';
import { ParcelToDeliver } from '../../../core/deliveries/driver.models';
import { ChangeRequest } from '../../../core/http/change-request';
import { FAILURE_REASONS, FailureReason } from '../../../core/shipments/delivery.models';
import { ChoiceField } from '../../../shared/ui/choice-field/choice-field';
import { Dialog } from '../../../shared/ui/dialog/dialog';
import { ChangeFailureNotice } from '../../../shared/ui/notice/change-failure-notice';
import { Message } from '../../../shared/ui/success-message/success-message';
import { PARCEL_ERRORS } from '../driver-errors';

interface FailureDraft {
  reason: string;
}

const failureSchema = schema<FailureDraft>((path) => required(path.reason));

/** Asks why the parcel was not delivered, and says what happens next before saving it. */
@Component({
  selector: 'app-failed-dialog',
  imports: [ChangeFailureNotice, ChoiceField, Dialog, FormRoot, TranslocoDirective],
  providers: [ChangeRequest],
  template: `
    <app-dialog
      *transloco="let t"
      [heading]="t('driver.failed.open')"
      [busy]="change.busy()"
      (closed)="closed.emit()"
    >
      <form id="failed" class="fields" [formRoot]="failureForm">
        <app-choice-field
          inputId="failure-reason"
          [label]="t('driver.failed.reason')"
          [choices]="choices(t)"
          [field]="failureForm.reason"
        />
      </form>
      <!-- Beside the buttons, so that the driver sees it without scrolling. -->
      <p dialogError class="next" role="status">
        @if (outcome(); as key) {
          {{ t('driver.failed.next.' + key) }}
        }
      </p>
      @if (change.failure(); as failure) {
        <app-change-failure-notice
          dialogError
          [failure]="failure"
          [specific]="errors"
          (reload)="outdated.emit()"
        />
      }
      <button dialogAction class="button" type="submit" form="failed" [disabled]="change.busy()">
        {{ t('driver.failed.confirm') }}
      </button>
    </app-dialog>
  `,
  styleUrl: '../dialog-fields.scss',
})
export class FailedDialog {
  private readonly driverApi = inject(DriverApi);
  protected readonly change = inject(ChangeRequest);

  readonly parcel = input.required<ParcelToDeliver>();
  readonly saved = output<Message>();
  readonly outdated = output();
  readonly closed = output();

  protected readonly errors = PARCEL_ERRORS;
  private readonly draft = signal<FailureDraft>({ reason: '' });
  protected readonly failureForm = form(this.draft, failureSchema, {
    submission: {
      action: () => this.save(),
      onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
    },
  });
  protected readonly outcome = computed(() => {
    const { reason } = this.draft();
    return reason && outcomeOf(reason as FailureReason, this.parcel().tryNumber);
  });

  protected choices(t: (key: string) => string) {
    return FAILURE_REASONS.map((value) => ({ value, label: t(`failureReasons.${value}`) }));
  }

  private async save(): Promise<void> {
    const number = this.parcel().trackingNumber;
    const reason = this.draft().reason as FailureReason;
    await this.change.send(this.driverApi.fail(number, reason), ({ next }) =>
      this.saved.emit({ key: `driver.failed.done.${next}`, params: { number } }),
    );
  }
}
