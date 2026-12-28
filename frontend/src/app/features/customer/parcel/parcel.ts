import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf, valueOf } from '../../../core/http/resource';
import { CityNames } from '../../../core/network/city-names';
import { CustomerShipmentApi } from '../../../core/shipments/customer-shipment-api';
import { TrackingApi } from '../../../core/shipments/tracking-api';
import { ErrorNotice, SpecificErrors } from '../../../shared/ui/notice/error-notice';
import { ParcelBand } from './parcel-band/parcel-band';
import { ParcelDetails } from './parcel-details/parcel-details';
import { ParcelHistory } from './parcel-history/parcel-history';
import { ParcelNotice } from './parcel-notice/parcel-notice';
import { ParcelSteps } from './parcel-steps/parcel-steps';

/** One parcel of the customer. Its history comes from another service, and can be late or missing. */
@Component({
  selector: 'app-parcel',
  imports: [
    ErrorNotice,
    ParcelBand,
    ParcelDetails,
    ParcelHistory,
    ParcelNotice,
    ParcelSteps,
    RouterLink,
    TranslocoDirective,
  ],
  providers: [CityNames],
  templateUrl: './parcel.html',
  styleUrl: './parcel.scss',
})
export class ParcelPage {
  private readonly shipmentApi = inject(CustomerShipmentApi);
  private readonly trackingApi = inject(TrackingApi);

  /** Bound to the route parameter. */
  readonly trackingNumber = input.required<string>();

  protected readonly errors: SpecificErrors = {
    notFound: 'customer.parcel.notFound',
    unavailable: 'customer.parcel.unavailable',
  };
  protected readonly shipment = rxResource({
    params: () => this.trackingNumber(),
    stream: ({ params }) => this.shipmentApi.find(params),
  });
  protected readonly error = computed(() => apiErrorOf(this.shipment));

  protected readonly history = rxResource({
    params: () => this.trackingNumber(),
    stream: ({ params }) => this.trackingApi.customerHistory(params),
  });
  protected readonly events = computed(() => valueOf(this.history) ?? []);
  protected readonly historyError = computed(() => apiErrorOf(this.history));

  constructor() {
    inject(CityNames); // asks for the names now, not after the parcels
  }
}
