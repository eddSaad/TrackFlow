import { Component, inject, input, output, signal } from '@angular/core';
import { applyWhen, form, FormRoot, required, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverApi } from '../../../core/deliveries/driver-api';
import { ParcelToDeliver } from '../../../core/deliveries/driver.models';
import { ChangeRequest } from '../../../core/http/change-request';
import { Receiver, RECEIVERS } from '../../../core/shipments/delivery.models';
import { requiredText } from '../../../shared/forms/text-rules';
import { ChoiceField } from '../../../shared/ui/choice-field/choice-field';
import { Dialog } from '../../../shared/ui/dialog/dialog';
import { ChangeFailureNotice } from '../../../shared/ui/notice/change-failure-notice';
import { Message } from '../../../shared/ui/success-message/success-message';
import { TextField } from '../../../shared/ui/text-field/text-field';
import { PARCEL_ERRORS } from '../driver-errors';

interface DeliveredDraft {
  receivedBy: string;
  name: string;
}

const NAME_MAX_LENGTH = 100;

const deliveredSchema = schema<DeliveredDraft>((path) => {
  required(path.receivedBy);
  applyWhen(
    path,
    ({ value }) => value().receivedBy === 'OTHER',
    (other) => requiredText(other.name, NAME_MAX_LENGTH),
  );
});

/** Asks who took the parcel, then saves the delivery. */
@Component({
  selector: 'app-delivered-dialog',
  imports: [ChangeFailureNotice, ChoiceField, Dialog, FormRoot, TextField, TranslocoDirective],
  providers: [ChangeRequest],
  template: `
    <app-dialog
      *transloco="let t; prefix: 'driver.delivered'"
      [heading]="t('open')"
      [busy]="change.busy()"
      (closed)="closed.emit()"
    >
      <form id="delivered" class="fields" [formRoot]="deliveredForm">
        <app-choice-field
          inputId="received-by"
          [label]="t('receivedBy')"
          [choices]="choices(t)"
          [field]="deliveredForm.receivedBy"
        />
        @if (draft().receivedBy === 'OTHER') {
          <app-text-field
            inputId="receiver-name"
            [label]="t('name')"
            [field]="deliveredForm.name"
          />
        }
      </form>
      @if (change.failure(); as failure) {
        <app-change-failure-notice
          dialogError
          [failure]="failure"
          [specific]="errors"
          (reload)="outdated.emit()"
        />
      }
      <button dialogAction class="button" type="submit" form="delivered" [disabled]="change.busy()">
        {{ t('confirm') }}
      </button>
    </app-dialog>
  `,
  styleUrl: '../dialog-fields.scss',
})
export class DeliveredDialog {
  private readonly driverApi = inject(DriverApi);
  protected readonly change = inject(ChangeRequest);

  readonly parcel = input.required<ParcelToDeliver>();
  readonly saved = output<Message>();
  readonly outdated = output();
  readonly closed = output();

  protected readonly errors = PARCEL_ERRORS;
  protected readonly draft = signal<DeliveredDraft>({ receivedBy: '', name: '' });
  protected readonly deliveredForm = form(this.draft, deliveredSchema, {
    submission: {
      action: () => this.save(),
      onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
    },
  });

  protected choices(t: (key: string, params?: object) => string) {
    const person = this.parcel().recipient.name;
    return RECEIVERS.map((value) => ({ value, label: t(`receivers.${value}`, { person }) }));
  }

  private async save(): Promise<void> {
    const { receivedBy, name } = this.draft();
    const number = this.parcel().trackingNumber;
    const delivered = {
      receivedBy: receivedBy as Receiver,
      name: receivedBy === 'OTHER' ? name.trim() : null,
    };
    await this.change.send(this.driverApi.deliver(number, delivered), () =>
      this.saved.emit({ key: 'driver.delivered.done', params: { number } }),
    );
  }
}
