import { Component, inject, input, linkedSignal, output } from '@angular/core';
import { form, FormRoot, required, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../../core/auth/session-store';
import { DriverCollectionApi } from '../../../../core/collections/driver-collection-api';
import {
  VISIT_FAILURES,
  VisitFailure,
} from '../../../../core/collections/driver-collection.models';
import { ChangeRequest } from '../../../../core/http/change-request';
import { ChoiceField } from '../../../../shared/ui/choice-field/choice-field';
import { Dialog } from '../../../../shared/ui/dialog/dialog';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { Message } from '../../../../shared/ui/success-message/success-message';
import { VISIT_ERRORS } from '../../driver-errors';

const reasonSchema = schema<{ reason: string }>((path) => required(path.reason));

/** Asks why the driver did not take the parcel. The backend decides what happens next. */
@Component({
  selector: 'app-not-collected-dialog',
  imports: [ChangeFailureNotice, ChoiceField, Dialog, FormRoot, TranslocoDirective],
  providers: [ChangeRequest],
  template: `
    <app-dialog
      *transloco="let t; prefix: 'driver.collections.failed'"
      [heading]="t('open')"
      [busy]="change.busy()"
      (closed)="closed.emit()"
    >
      <form id="not-collected" class="fields" [formRoot]="reasonForm">
        <app-choice-field
          inputId="visit-failure"
          [label]="t('reason')"
          [choices]="choices(t)"
          [field]="reasonForm.reason"
        />
      </form>
      @if (change.failure(); as failure) {
        <app-change-failure-notice
          dialogError
          [failure]="failure"
          [specific]="errors"
          (reload)="outdated.emit()"
        />
      }
      <button
        dialogAction
        class="button"
        type="submit"
        form="not-collected"
        [disabled]="change.busy()"
      >
        {{ t('confirm') }}
      </button>
    </app-dialog>
  `,
  styleUrl: '../../dialog-fields.scss',
})
export class NotCollectedDialog {
  private readonly collectionApi = inject(DriverCollectionApi);
  private readonly driverType = inject(SessionStore).driverType;
  protected readonly change = inject(ChangeRequest);

  readonly visitId = input.required<string>();
  readonly suggested = input.required<VisitFailure | ''>();
  readonly saved = output<Message>();
  readonly outdated = output();
  readonly closed = output();

  protected readonly errors = VISIT_ERRORS;
  private readonly draft = linkedSignal<{ reason: string }>(() => ({ reason: this.suggested() }));
  protected readonly reasonForm = form(this.draft, reasonSchema, {
    submission: {
      action: () => this.save(),
      onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
    },
  });

  /** A van is the largest vehicle: nobody else could take the parcel. */
  protected choices(t: (key: string) => string) {
    return VISIT_FAILURES.filter(
      (reason) => reason !== 'TOO_HEAVY' || this.driverType() === 'MOTORBIKE',
    ).map((value) => ({ value, label: t(`reasons.${value}`) }));
  }

  private async save(): Promise<void> {
    const reason = this.draft().reason as VisitFailure;
    await this.change.send(
      this.collectionApi.fail(this.visitId(), reason),
      ({ next, closingReason }) =>
        this.saved.emit({
          key: `driver.collections.failed.done.${closingReason ?? next}`,
          params: {},
        }),
    );
  }
}
