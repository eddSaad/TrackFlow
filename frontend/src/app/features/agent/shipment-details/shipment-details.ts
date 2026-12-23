import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { toApiError } from '../../../core/http/api-error';
import { ShipmentApi } from '../../../core/shipments/shipment-api';
import { Shipment } from '../../../core/shipments/shipment.models';
import { ErrorNotice } from '../../../shared/ui/notice/error-notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { StatusBadge } from '../../../shared/ui/status-badge/status-badge';
import { ShipmentSearch } from '../shipment-search/shipment-search';
import { HistoryCard } from './history-card/history-card';
import { ParcelCard } from './parcel-card/parcel-card';
import { ShipmentHistory } from './shipment-history';
import { StatusUpdate } from './status-update/status-update';

@Component({
  selector: 'app-shipment-details',
  imports: [
    ErrorNotice,
    HistoryCard,
    PageHeader,
    ParcelCard,
    ShipmentSearch,
    StatusBadge,
    StatusUpdate,
    TranslocoDirective,
  ],
  providers: [ShipmentHistory],
  templateUrl: './shipment-details.html',
  styleUrl: './shipment-details.scss',
})
export class ShipmentDetails {
  private readonly shipmentApi = inject(ShipmentApi);
  protected readonly history = inject(ShipmentHistory);

  /** Bound to the route parameter. */
  readonly trackingNumber = input.required<string>();

  protected readonly shipment = rxResource({
    params: () => this.trackingNumber(),
    stream: ({ params }) => this.shipmentApi.find(params),
  });

  protected readonly loadError = computed(() => {
    const error = this.shipment.error();
    return error ? toApiError(error) : null;
  });

  constructor() {
    effect(() => {
      this.trackingNumber();
      untracked(() => this.loadHistory());
    });
  }

  protected loadHistory(): void {
    this.history.load(this.trackingNumber());
  }

  protected reload(): void {
    this.shipment.reload();
    this.loadHistory();
  }

  protected showUpdate(updated: Shipment): void {
    this.shipment.set(updated);
    this.history.waitForStatus(updated.trackingNumber, updated.status);
  }
}
