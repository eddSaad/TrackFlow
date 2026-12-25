import { Component, computed, inject, input, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChangeRequest } from '../../../../core/http/change-request';
import { DispatchApi } from '../../../../core/transports/dispatch-api';
import { Arrival } from '../../../../core/transports/transport.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { TickAll } from '../../../../shared/parcels/tick-all';
import { ConfirmDialog } from '../../../../shared/ui/confirm-dialog/confirm-dialog';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { ArrivalTable } from '../arrival-table/arrival-table';
import { ParcelScan } from '../parcel-scan';

/** The dispatcher ticks the parcels that he sees, then confirms that the transport is back. */
@Component({
  selector: 'app-arrival-check',
  imports: [
    ArrivalTable,
    ChangeFailureNotice,
    ConfirmDialog,
    CountedPipe,
    ParcelScan,
    TickAll,
    TranslocoDirective,
  ],
  providers: [ChangeRequest],
  templateUrl: './arrival-check.html',
  styleUrls: ['../check.scss', './arrival-check.scss'],
})
export class ArrivalCheck {
  private readonly dispatchApi = inject(DispatchApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);

  readonly arrival = input.required<Arrival>();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'dispatcher.arrivals.conflict',
    notFound: 'dispatcher.arrivals.conflict',
  };
  protected readonly asking = signal(false);

  private readonly parcels = computed(() => this.arrival().parcels);
  protected readonly selection = new ParcelSelection(this.parcels);

  /** What the transport must bring here. */
  protected readonly expected = computed(() =>
    this.parcels().filter(({ direction }) => direction !== 'TO_AGENCY'),
  );
  /** What the van had to leave at the agencies. */
  protected readonly leftAtAgencies = computed(() =>
    this.parcels().filter(({ direction }) => direction === 'TO_AGENCY'),
  );
  protected readonly unticked = computed(() => ({
    expected: this.expected().filter(({ trackingNumber }) => !this.isTicked(trackingNumber)),
    leftAtAgencies: this.leftAtAgencies().filter(
      ({ trackingNumber }) => !this.isTicked(trackingNumber),
    ),
  }));
  protected readonly onRoad = computed(() => this.arrival().state === 'ON_ROAD');
  protected readonly request = computed(() =>
    this.dispatchApi.confirmArrival(this.arrival().id, this.selection.ticked()),
  );

  protected confirm(): void {
    this.page.clearMessage();
    if (this.onRoad() && !this.selection.allTicked()) {
      this.asking.set(true);
    } else if (this.selection.check()) {
      void this.change.send(this.request(), () => this.finish());
    }
  }

  protected finish(): void {
    const parcels = this.selection.ticked().length;
    this.asking.set(false);
    this.selection.tickAll(false);
    this.page.succeed({
      key: parcels ? 'dispatcher.arrivals.done' : 'dispatcher.arrivals.doneEmpty',
      params: { driver: this.arrival().driver.name },
      parcels,
    });
  }

  protected reload(): void {
    this.asking.set(false);
    this.change.failure.set(null);
    this.page.reload();
  }

  private isTicked(trackingNumber: string): boolean {
    return this.selection.isTicked(trackingNumber);
  }
}
