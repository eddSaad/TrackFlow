import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../core/auth/session-store';
import { apiErrorOf } from '../../core/http/resource';
import { CityNames } from '../../core/network/city-names';
import { PublicShipmentApi } from '../../core/shipments/public-shipment-api';
import { ErrorNotice, SpecificErrors } from '../../shared/ui/notice/error-notice';
import { PublicHeader } from '../../shared/ui/public-header/public-header';
import { ShipmentSearch, toTrackingNumber } from '../../shared/ui/shipment-search/shipment-search';
import { TrackResult } from './track-result/track-result';

/** Where a parcel is, for everybody who has its number. */
@Component({
  selector: 'app-track',
  imports: [ErrorNotice, PublicHeader, RouterLink, ShipmentSearch, TrackResult, TranslocoDirective],
  providers: [CityNames],
  templateUrl: './track.html',
  styleUrl: './track.scss',
})
export class TrackPage {
  private readonly api = inject(PublicShipmentApi);
  protected readonly session = inject(SessionStore);

  /** Bound to the route parameter. Empty before the first search. */
  readonly trackingNumber = input('', { transform: toTrackingNumber });

  protected readonly errors: SpecificErrors = {
    notFound: 'track.notFound',
    unavailable: 'track.unavailable',
  };
  protected readonly shipment = rxResource({
    params: () => this.trackingNumber() || undefined,
    stream: ({ params }) => this.api.find(params),
  });
  protected readonly error = computed(() => apiErrorOf(this.shipment));

  constructor() {
    inject(CityNames); // asks for the names now, not after the parcels
  }
}
