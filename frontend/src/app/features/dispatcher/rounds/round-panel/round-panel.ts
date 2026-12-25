import { Component, computed, inject, input, ResourceRef, signal } from '@angular/core';
import { form, FormRoot, required, schema } from '@angular/forms/signals';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChangeRequest } from '../../../../core/http/change-request';
import { valueOf } from '../../../../core/http/resource';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Driver } from '../../../../core/staff/staff.models';
import { DispatchApi } from '../../../../core/transports/dispatch-api';
import { Round } from '../../../../core/transports/transport.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { DriverSelect } from '../../driver-select/driver-select';
import { totalsOf } from '../round-totals';

const roundSchema = schema<{ driverId: string }>((path) => required(path.driverId));

/** Totals of a round, and the choice of its driver before it starts. */
@Component({
  selector: 'app-round-panel',
  imports: [
    ChangeFailureNotice,
    DriverSelect,
    FormRoot,
    LocalNumberPipe,
    RouterLink,
    TranslocoDirective,
  ],
  providers: [ChangeRequest],
  templateUrl: './round-panel.html',
  styleUrls: ['../../../../shared/ui/lines.scss', './round-panel.scss'],
})
export class RoundPanel {
  private readonly dispatchApi = inject(DispatchApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);
  protected readonly language = inject(LanguageService).current;

  readonly round = input.required<Round>();
  readonly drivers = input.required<ResourceRef<Driver[] | undefined>>();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'dispatcher.rounds.conflict',
    invalid: 'dispatcher.driver.refused',
  };
  protected readonly totals = computed(() => totalsOf(this.round()));
  protected readonly hasDrivers = computed(() => (valueOf(this.drivers()) ?? []).length > 0);

  private readonly model = signal({ driverId: '' });
  protected readonly roundForm = form(this.model, roundSchema, {
    submission: {
      action: () => this.start(),
      onInvalid: (field) => field.driverId().focusBoundControl(),
    },
  });

  private async start(): Promise<void> {
    const round = { time: this.round().time, driverId: this.model().driverId };
    this.page.clearMessage();
    await this.change.send(this.dispatchApi.startRound(round), ({ time, driver }) =>
      this.page.succeed({
        key: 'dispatcher.rounds.done',
        params: { time, driver: driver?.name ?? '' },
      }),
    );
  }
}
