import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../core/i18n/language.service';
import { Trip } from '../../../core/transports/transport.models';
import { LocalDateTimePipe, LocalNumberPipe } from '../../../shared/format/locale-format.pipes';
import { totalWeight } from '../total-weight';
import { TripTable } from './trip-table/trip-table';

/** A trip on the road or back: nothing can change anymore. */
@Component({
  selector: 'app-started-trip',
  imports: [LocalDateTimePipe, LocalNumberPipe, TranslocoDirective, TripTable],
  template: `
    <div class="split" *transloco="let t">
      <app-trip-table class="split__main" [parcels]="trip().parcels" />
      <dl class="split__side lines">
        <div class="lines__item">
          <dt>{{ t('dispatcher.driver.intercity') }}</dt>
          <dd>
            <bdi>{{ trip().driver.name }}</bdi>
          </dd>
        </div>
        <div class="lines__item">
          <dt>{{ t('dispatcher.trips.departure') }}</dt>
          <dd>{{ trip().departure | localDateTime: language() }}</dd>
        </div>
        <div class="lines__item">
          <dt>{{ t('dispatcher.trips.parcels') }}</dt>
          <dd>{{ trip().parcels.length }}</dd>
        </div>
        <div class="lines__item">
          <dt>{{ t('dispatcher.totalWeight') }}</dt>
          <dd>{{ t('units.kg', { value: weight() | localNumber: language() }) }}</dd>
        </div>
      </dl>
    </div>
  `,
  styleUrls: ['../panel.scss', '../../../shared/ui/lines.scss'],
})
export class StartedTrip {
  protected readonly language = inject(LanguageService).current;

  readonly trip = input.required<Trip>();

  protected readonly weight = computed(() => totalWeight(this.trip().parcels));
}
