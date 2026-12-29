import { Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { DispatchCollectionApi } from '../../../../core/collections/dispatch-collection-api';
import { DriverReceipt } from '../../../../core/collections/dispatch-collection.models';
import { ChangeFailure, ChangeRequest } from '../../../../core/http/change-request';
import { LanguageService } from '../../../../core/i18n/language.service';
import { VisitTimeText } from '../../../../shared/collections/visit-time-text';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { Tick } from '../../../../shared/parcels/tick';
import { TickAll } from '../../../../shared/parcels/tick-all';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';

/** Why nothing was confirmed, when the list must be loaded again. */
export interface ReceiptProblem extends Pick<ChangeFailure, 'refusedParcels' | 'expectedAmount'> {
  /** Name of the driver. */
  driver: string;
}

/** The parcels and the cash of one driver. A parcel without a tick stays with the driver. */
@Component({
  selector: 'app-receive-from-driver',
  imports: [
    ChangeFailureNotice,
    CountedPipe,
    LocalNumberPipe,
    Tick,
    TickAll,
    TranslocoDirective,
    VisitTimeText,
  ],
  providers: [ChangeRequest],
  templateUrl: './receive-from-driver.html',
  styleUrls: [
    '../../panel.scss',
    '../../../../shared/ui/lines.scss',
    '../../../../shared/ui/table/table.scss',
    '../collection-table.scss',
    './receive-from-driver.scss',
  ],
})
export class ReceiveFromDriver {
  private readonly collectionApi = inject(DispatchCollectionApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);
  protected readonly language = inject(LanguageService).current;

  readonly receipt = input.required<DriverReceipt>();
  readonly started = output();
  readonly outdated = output<ReceiptProblem>();

  protected readonly parcels = computed(() => this.receipt().parcels);
  protected readonly selection = new ParcelSelection(this.parcels, true);
  /** In cents, because the sum of decimal numbers is not exact. The backend checks it. */
  protected readonly cash = computed(() => {
    const cents = this.parcels()
      .filter(({ trackingNumber }) => this.selection.isTicked(trackingNumber))
      .reduce((total, { cash }) => total + Math.round(cash * 100), 0);
    return cents / 100;
  });

  protected async confirm(): Promise<void> {
    this.page.clearMessage();
    this.started.emit();
    if (!this.selection.check()) {
      return;
    }
    const { driver } = this.receipt();
    const trackingNumbers = this.selection.ticked();
    const cashReceived = this.cash();
    const received = { driverId: driver.id, trackingNumbers, cashReceived };
    await this.change.send(this.collectionApi.receive(received), () =>
      this.page.succeed({
        key: 'dispatcher.collections.toReceive.done',
        params: { driver: driver.name },
        parcels: trackingNumbers.length,
        amount: cashReceived,
      }),
    );
    const { refusedParcels = [], expectedAmount = null } = this.change.failure() ?? {};
    if (refusedParcels.length > 0 || expectedAmount !== null) {
      this.change.failure.set(null);
      this.outdated.emit({ driver: driver.name, refusedParcels, expectedAmount });
    }
  }
}
