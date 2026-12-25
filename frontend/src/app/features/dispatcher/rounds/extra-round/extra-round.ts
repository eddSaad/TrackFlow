import { Component, computed, inject, input, output, ResourceRef, signal } from '@angular/core';
import { form, FormRoot, required, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChangeRequest } from '../../../../core/http/change-request';
import { valueOf } from '../../../../core/http/resource';
import { Driver } from '../../../../core/staff/staff.models';
import { networkTime } from '../../../../core/time/network-time';
import { DispatchApi } from '../../../../core/transports/dispatch-api';
import { NewRound } from '../../../../core/transports/transport.models';
import { Dialog } from '../../../../shared/ui/dialog/dialog';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { DriverSelect } from '../../driver-select/driver-select';

const extraRoundSchema = schema<NewRound>((path) => {
  required(path.time);
  required(path.driverId);
});

/** Starts a round at another time than the planned ones. */
@Component({
  selector: 'app-extra-round',
  imports: [ChangeFailureNotice, Dialog, DriverSelect, FormRoot, TextField, TranslocoDirective],
  providers: [ChangeRequest],
  template: `
    <app-dialog
      *transloco="let t; prefix: 'dispatcher'"
      [heading]="t('rounds.extra.title')"
      [busy]="change.busy()"
      (closed)="closed.emit()"
    >
      <p class="text">{{ t('rounds.extra.text') }}</p>
      <form id="extra-round" class="fields" [formRoot]="roundForm">
        <app-text-field
          inputId="extra-time"
          type="time"
          [label]="t('rounds.extra.time')"
          [field]="roundForm.time"
        />
        <app-driver-select
          inputId="extra-driver"
          [label]="t('driver.van')"
          [field]="roundForm.driverId"
          [drivers]="drivers()"
        />
      </form>
      @if (change.failure(); as failure) {
        <app-change-failure-notice
          dialogError
          [failure]="failure"
          [specific]="specificErrors"
          (reload)="closed.emit(); page.reload()"
        />
      }
      @if (hasDrivers()) {
        <button
          dialogAction
          class="button"
          type="submit"
          form="extra-round"
          [disabled]="change.busy()"
        >
          {{ t('rounds.send') }}
        </button>
      }
    </app-dialog>
  `,
  styles: `
    .text {
      margin: 0;
    }

    .fields {
      display: flex;
      flex-direction: column;
      gap: 18px;
    }
  `,
})
export class ExtraRound {
  private readonly dispatchApi = inject(DispatchApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);

  readonly drivers = input.required<ResourceRef<Driver[] | undefined>>();
  readonly closed = output();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'dispatcher.rounds.conflict',
    invalid: 'dispatcher.driver.refused',
  };
  protected readonly hasDrivers = computed(() => (valueOf(this.drivers()) ?? []).length > 0);

  private readonly model = signal<NewRound>({ time: networkTime(), driverId: '' });
  protected readonly roundForm = form(this.model, extraRoundSchema, {
    submission: {
      action: () => this.start(),
      onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
    },
  });

  private async start(): Promise<void> {
    await this.change.send(this.dispatchApi.startRound(this.model()), ({ time, driver }) => {
      this.closed.emit();
      this.page.succeed({
        key: 'dispatcher.rounds.done',
        params: { time, driver: driver?.name ?? '' },
      });
    });
  }
}
