import { Component, inject, input, output, signal } from '@angular/core';
import { form, FormRoot, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { HomesApi } from '../../../../core/deliveries/homes-api';
import { HomeParcel } from '../../../../core/deliveries/homes.models';
import { ChangeRequest } from '../../../../core/http/change-request';
import { requiredText } from '../../../../shared/forms/text-rules';
import { Dialog } from '../../../../shared/ui/dialog/dialog';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { ownCityName } from '../../own-city';

const STREET_MAX_LENGTH = 255;

const addressSchema = schema<{ street: string }>((path) =>
  requiredText(path.street, STREET_MAX_LENGTH),
);

/** Replaces a street that the driver did not find. */
@Component({
  selector: 'app-correct-address',
  imports: [ChangeFailureNotice, Dialog, FormRoot, TextField, TranslocoDirective],
  providers: [ChangeRequest],
  template: `
    <app-dialog
      *transloco="let t; prefix: 'dispatcher.homes.address'"
      [heading]="t('open')"
      [busy]="change.busy()"
      (closed)="closed.emit()"
    >
      <p class="help">{{ t('help', { city: city() }) }}</p>
      <dl class="lines">
        <div class="lines__item">
          <dt>{{ t('phone') }}</dt>
          <dd>
            <span dir="ltr">{{ parcel().recipient.phone }}</span>
          </dd>
        </div>
        <div class="lines__item">
          <dt>{{ t('old') }}</dt>
          <dd>
            <bdi>{{ parcel().streetAddress }}</bdi>
          </dd>
        </div>
      </dl>
      <form id="correct-address" [formRoot]="addressForm">
        <app-text-field inputId="new-street" [label]="t('new')" [field]="addressForm.street" />
      </form>
      @if (change.failure(); as failure) {
        <app-change-failure-notice
          dialogError
          [failure]="failure"
          [specific]="specificErrors"
          (reload)="closed.emit(); page.reload()"
        />
      }
      <button
        dialogAction
        class="button"
        type="submit"
        form="correct-address"
        [disabled]="change.busy()"
      >
        {{ t('save') }}
      </button>
    </app-dialog>
  `,
  styleUrl: '../../../../shared/ui/lines.scss',
  styles: '.help { margin: 0; }',
})
export class CorrectAddress {
  private readonly homesApi = inject(HomesApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);
  protected readonly city = ownCityName();

  readonly parcel = input.required<HomeParcel>();
  readonly closed = output();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'dispatcher.homes.address.gone',
    notFound: 'dispatcher.homes.address.gone',
  };
  private readonly model = signal({ street: '' });
  protected readonly addressForm = form(this.model, addressSchema, {
    submission: {
      action: () => this.save(),
      onInvalid: (field) => field.street().focusBoundControl(),
    },
  });

  private async save(): Promise<void> {
    const number = this.parcel().trackingNumber;
    const street = this.model().street.trim();
    await this.change.send(this.homesApi.correctAddress(number, street), () => {
      this.closed.emit();
      this.page.succeed({ key: 'dispatcher.homes.address.done', params: { number } });
    });
  }
}
