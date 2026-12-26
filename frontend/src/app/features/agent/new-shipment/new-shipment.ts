import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { forkJoin } from 'rxjs';
import { SessionStore } from '../../../core/auth/session-store';
import { valueOf } from '../../../core/http/resource';
import { NetworkApi } from '../../../core/network/network-api';
import { CreationResult } from '../../../core/shipments/shipment.models';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { NoAgencyNotice } from '../own-agency/no-agency-notice';
import { ShipmentCreated } from './shipment-created/shipment-created';
import { ShipmentForm } from './shipment-form/shipment-form';

/** The form, then its result. Each new form is a new component, so it starts empty. */
@Component({
  selector: 'app-new-shipment',
  imports: [NoAgencyNotice, PageHeader, ShipmentCreated, ShipmentForm, TranslocoDirective],
  templateUrl: './new-shipment.html',
})
export class NewShipmentPage {
  private readonly networkApi = inject(NetworkApi);

  protected readonly agencyId = inject(SessionStore).agencyId;
  protected readonly result = signal<CreationResult | null>(null);

  protected readonly network = rxResource({
    params: () => this.agencyId() ?? undefined,
    stream: ({ params }) =>
      forkJoin({
        regions: this.networkApi.regions(),
        cities: this.networkApi.cities(),
        origin: this.networkApi.agency(params),
      }),
  });
  protected readonly cities = computed(() => valueOf(this.network)?.cities ?? []);
}
