import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../core/i18n/language.service';
import { CityNames } from '../../../core/network/city-names';
import { PublicShipment } from '../../../core/shipments/public-shipment-api';
import { publicStatusKey } from '../../../core/shipments/status-words';
import { LocalDayPipe } from '../../../shared/format/locale-format.pipes';
import { StatusBadge } from '../../../shared/ui/status-badge/status-badge';

@Component({
  selector: 'app-track-result',
  imports: [LocalDayPipe, StatusBadge, TranslocoDirective],
  template: `
    <section *transloco="let t; prefix: 'track'" class="card result">
      @let found = shipment();
      <div class="result__header">
        <h2 class="result__number">
          <span dir="ltr">{{ found.trackingNumber }}</span>
        </h2>
        <app-status-badge [status]="found.status" [words]="words()" />
      </div>
      <dl class="lines">
        <div class="lines__item">
          <dt>{{ t(sameCity() ? 'city' : 'route') }}</dt>
          <dd>
            @let from = cities.of(found.originCityCode);
            {{
              sameCity() ? from : t('fromTo', { from, to: cities.of(found.destinationCityCode) })
            }}
          </dd>
        </div>
        @if (found.expectedDeliveryDate; as day) {
          <div class="lines__item">
            <dt>{{ t('expected') }}</dt>
            <dd>{{ day | localDay: language() : 'long' }}</dd>
          </div>
        }
      </dl>
    </section>
  `,
  styleUrls: ['../../../shared/ui/lines.scss', './track-result.scss'],
})
export class TrackResult {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<PublicShipment>();

  protected readonly words = computed(() => publicStatusKey(this.shipment().status));
  protected readonly sameCity = computed(
    () => this.shipment().originCityCode === this.shipment().destinationCityCode,
  );
}
