import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { HomesApi } from '../../../../core/deliveries/homes-api';
import { HomeReturns } from '../../../../core/deliveries/homes.models';
import { ChangeRequest } from '../../../../core/http/change-request';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { Tick } from '../../../../shared/parcels/tick';
import { TickAll } from '../../../../shared/parcels/tick-all';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { ParcelScan } from '../parcel-scan';
import { PutWith } from '../put-with';

/** The parcels that a driver did not deliver. The others stay with this driver: none becomes missing. */
@Component({
  selector: 'app-return-check',
  imports: [
    ChangeFailureNotice,
    CountedPipe,
    LocalNumberPipe,
    ParcelScan,
    PutWith,
    Tick,
    TickAll,
    TranslocoDirective,
  ],
  providers: [ChangeRequest],
  templateUrl: './return-check.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', '../check.scss'],
})
export class ReturnCheck {
  private readonly homesApi = inject(HomesApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);
  protected readonly language = inject(LanguageService).current;

  readonly returns = input.required<HomeReturns>();

  protected readonly specificErrors: SpecificErrors = { conflict: 'parcels.conflict' };
  protected readonly selection = new ParcelSelection(computed(() => this.returns().parcels));

  protected confirm(): void {
    this.page.clearMessage();
    if (!this.selection.check()) {
      return;
    }
    const { driver } = this.returns();
    const trackingNumbers = this.selection.ticked();
    const key = this.selection.allTicked() ? 'done' : 'doneSome';
    void this.change.send(
      this.homesApi.confirmReturns({ driverId: driver.id, trackingNumbers }),
      () => {
        this.selection.tickAll(false);
        this.page.succeed({
          key: `dispatcher.arrivals.returns.${key}`,
          params: { driver: driver.name },
          parcels: trackingNumbers.length,
        });
      },
    );
  }
}
