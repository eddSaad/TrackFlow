import { Component, inject, input, output, signal } from '@angular/core';
import { form, FormRoot, required, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChangeRequest } from '../../../../core/http/change-request';
import { Call, CALL_RESULTS, CallResult } from '../../../../core/shipments/call.models';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { limitLength } from '../../../../shared/forms/text-rules';
import { ChoiceField } from '../../../../shared/ui/choice-field/choice-field';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';

interface CallDraft {
  result: string;
  note: string;
}

const EMPTY_DRAFT: CallDraft = { result: '', note: '' };
const NOTE_MAX_LENGTH = 200;

const callSchema = schema<CallDraft>((path) => {
  required(path.result);
  limitLength(path.note, NOTE_MAX_LENGTH);
});

@Component({
  selector: 'app-call-form',
  imports: [ChangeFailureNotice, ChoiceField, FormRoot, TextField, TranslocoDirective],
  providers: [ChangeRequest],
  template: `
    <form class="form" *transloco="let t; prefix: 'agent.calls'" [formRoot]="callForm">
      <app-choice-field
        inputId="call-result"
        [label]="t('add')"
        [field]="callForm.result"
        [choices]="choices(t)"
      />
      <app-text-field
        inputId="call-note"
        [label]="t('note')"
        [hint]="t('noteHint')"
        [field]="callForm.note"
      />
      @if (change.failure(); as failure) {
        <app-change-failure-notice
          [failure]="failure"
          [specific]="{ forbidden: 'agent.calls.forbidden' }"
          (reload)="outdated.emit()"
        />
      }
      <button class="button" type="submit" [disabled]="change.busy()">{{ t('submit') }}</button>
    </form>
  `,
  styles: `
    .form {
      display: flex;
      flex-direction: column;
      gap: 18px;
    }

    .button {
      align-self: flex-start;
    }
  `,
})
export class CallForm {
  private readonly shipmentApi = inject(ShipmentApi);
  protected readonly change = inject(ChangeRequest);

  readonly trackingNumber = input.required<string>();
  readonly started = output();
  readonly added = output<Call>();
  readonly outdated = output();

  private readonly draft = signal(EMPTY_DRAFT);
  protected readonly callForm = form(this.draft, callSchema, {
    submission: {
      action: () => this.add(),
      onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
    },
  });

  protected choices(t: (key: string) => string) {
    return CALL_RESULTS.map((value) => ({ value, label: t(`results.${value}`) }));
  }

  private async add(): Promise<void> {
    this.started.emit();
    const { result, note } = this.draft();
    const call = { result: result as CallResult, note: note.trim() || null };
    await this.change.send(this.shipmentApi.addCall(this.trackingNumber(), call), (added) => {
      // A field that loses the focus after the reset would show an error.
      (document.activeElement as HTMLElement | null)?.blur();
      this.callForm().reset(EMPTY_DRAFT);
      this.added.emit(added);
    });
  }
}
