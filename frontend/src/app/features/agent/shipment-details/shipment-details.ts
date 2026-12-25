import {
  Component,
  computed,
  effect,
  ElementRef,
  inject,
  Injector,
  input,
  linkedSignal,
  untracked,
  viewChild,
} from '@angular/core';
import { rxResource, toObservable } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { filter } from 'rxjs';
import { apiErrorOf, valueOf } from '../../../core/http/resource';
import { NetworkApi } from '../../../core/network/network-api';
import { ShipmentApi } from '../../../core/shipments/shipment-api';
import { Shipment } from '../../../core/shipments/shipment.models';
import { focusLater } from '../../../shared/focus-later';
import { ErrorNotice } from '../../../shared/ui/notice/error-notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { StatusBadge } from '../../../shared/ui/status-badge/status-badge';
import { Message, SuccessMessage } from '../../../shared/ui/success-message/success-message';
import { ShipmentSearch } from '../shipment-search/shipment-search';
import { ActionDialog } from './action-dialog/action-dialog';
import { CallsCard } from './calls-card/calls-card';
import { DetailsCard } from './details-card/details-card';
import { HistoryCard } from './history-card/history-card';
import { ShipmentActions } from './shipment-actions/shipment-actions';
import { ConfirmedAction, SHIPMENT_ACTIONS } from './shipment-action';
import { ShipmentHistory } from './shipment-history';
import { TriesCard } from './tries-card/tries-card';

@Component({
  selector: 'app-shipment-details',
  imports: [
    ActionDialog,
    CallsCard,
    DetailsCard,
    ErrorNotice,
    HistoryCard,
    PageHeader,
    ShipmentActions,
    ShipmentSearch,
    StatusBadge,
    SuccessMessage,
    TranslocoDirective,
    TriesCard,
  ],
  providers: [ShipmentHistory],
  templateUrl: './shipment-details.html',
  styleUrl: './shipment-details.scss',
})
export class ShipmentDetails {
  private readonly shipmentApi = inject(ShipmentApi);
  private readonly networkApi = inject(NetworkApi);
  private readonly injector = inject(Injector);
  private readonly heading = viewChild<ElementRef<HTMLElement>>('heading');
  protected readonly history = inject(ShipmentHistory);

  /** Bound to the route parameter. */
  readonly trackingNumber = input.required<string>();

  protected readonly shipment = rxResource({
    params: () => this.trackingNumber(),
    stream: ({ params }) => this.shipmentApi.find(params),
  });

  protected readonly loadError = computed(() => apiErrorOf(this.shipment));

  /** Emits nothing while the shipment loads: the status could be an old one. */
  private readonly currentStatus = toObservable(
    computed(() => (this.shipment.isLoading() ? undefined : valueOf(this.shipment)?.status)),
  ).pipe(filter((status) => status !== undefined));

  private readonly cityList = rxResource({ stream: () => this.networkApi.cities() });
  protected readonly cities = computed(() => valueOf(this.cityList) ?? []);

  // Both belong to one shipment: another tracking number removes them.
  protected readonly action = linkedSignal<string, ConfirmedAction | null>({
    source: this.trackingNumber,
    computation: () => null,
  });
  protected readonly success = linkedSignal<string, Message | null>({
    source: this.trackingNumber,
    computation: () => null,
  });

  constructor() {
    effect(() => {
      this.trackingNumber();
      untracked(() => this.loadHistory());
    });
  }

  protected loadHistory(): void {
    this.history.load(this.trackingNumber(), this.currentStatus);
  }

  protected start(action: ConfirmedAction): void {
    this.success.set(null);
    this.action.set(action);
  }

  protected reload(): void {
    this.action.set(null);
    this.shipment.reload();
    this.loadHistory();
  }

  protected finish(action: ConfirmedAction, before: Shipment, after: Shipment): void {
    this.action.set(null);
    this.shipment.set(after);
    this.success.set({ key: `agent.${SHIPMENT_ACTIONS[action].texts}.done`, params: {} });
    if (after.status !== before.status) {
      this.history.waitForStatus(after.trackingNumber, after.status);
    }
    focusLater(() => this.heading(), this.injector);
  }
}
