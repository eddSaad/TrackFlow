import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import {
  CustomerEvent,
  CustomerShipment,
} from '../../../../core/shipments/customer-shipment.models';
import { senderStatusKey } from '../../../../core/shipments/status-words';
import {
  LocalNumberPipe,
  ShortDayOfPipe,
  ShortDayPipe,
} from '../../../../shared/format/locale-format.pipes';
import { bandFact } from './band-fact';

/** Number and status of the parcel, with the date or the amount that matters now. */
@Component({
  selector: 'app-parcel-band',
  imports: [LocalNumberPipe, ShortDayOfPipe, ShortDayPipe, TranslocoDirective],
  template: `
    <div class="band" *transloco="let t">
      <div class="band__content parcel">
        <div>
          <h1 class="parcel__number">
            <span dir="ltr">{{ shipment().trackingNumber }}</span>
          </h1>
          <p class="parcel__status">{{ t(status()) }}</p>
        </div>
        @if (fact(); as current) {
          <div class="parcel__fact">
            <span>{{ t('customer.band.' + current.label) }}</span>
            <strong class="parcel__value">
              @if ('day' in current) {
                {{ current.day | shortDay: language() }}
              } @else if ('instant' in current) {
                {{ current.instant | shortDayOf: language() }}
              } @else {
                {{ t('units.mad', { value: (current.amount | localNumber: language()) }) }}
              }
            </strong>
          </div>
        }
      </div>
    </div>
  `,
  styleUrl: './parcel-band.scss',
})
export class ParcelBand {
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<CustomerShipment>();
  readonly events = input.required<readonly CustomerEvent[]>();

  protected readonly status = computed(() =>
    senderStatusKey(this.shipment().status, this.shipment().givenBackAt !== null),
  );
  protected readonly fact = computed(() => bandFact(this.shipment(), this.events()));
}
