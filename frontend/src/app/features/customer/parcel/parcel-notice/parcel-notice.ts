import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import {
  AgencyPlace,
  CustomerEvent,
  CustomerShipment,
} from '../../../../core/shipments/customer-shipment.models';
import { ShortDayPipe } from '../../../../shared/format/locale-format.pipes';
import { Notice } from '../../../../shared/ui/notice/notice';
import { TakeBackNotice } from '../../take-back-notice';
import { lastEvent } from '../last-event';
import { noticeOf } from './notice-of';

@Component({
  selector: 'app-parcel-notice',
  imports: [Notice, RouterLink, ShortDayPipe, TakeBackNotice, TranslocoDirective],
  templateUrl: './parcel-notice.html',
  styleUrl: './parcel-notice.scss',
})
export class ParcelNotice {
  private readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<CustomerShipment>();
  readonly events = input.required<readonly CustomerEvent[]>();

  protected readonly name = computed(() => noticeOf(this.shipment(), this.events()));
  protected readonly reason = computed(
    () => lastEvent(this.events(), 'DELIVERY_FAILED')?.failureReason,
  );
  protected readonly origin = computed(() => this.placeOf(this.shipment().origin));
  protected readonly destination = computed(() => this.placeOf(this.shipment().destination));

  private placeOf({ agencyName, cityCode }: AgencyPlace) {
    return { agency: agencyName, city: this.cities.of(cityCode) };
  }
}
