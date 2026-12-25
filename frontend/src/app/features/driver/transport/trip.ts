import { Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { CityNames } from '../../../core/network/city-names';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { LOAD_ERRORS } from '../driver-errors';
import { CurrentTransport } from './current-transport';
import { NoTransport } from './no-transport';
import { ParcelLines } from './parcel-lines';

/** The trip of an intercity driver, to read only: the dispatcher of the other city confirms the parcels. */
@Component({
  selector: 'app-trip',
  imports: [CountedPipe, NoTransport, ParcelLines, TranslocoDirective, WorkPage],
  providers: [CityNames, CurrentTransport],
  template: `
    @let trip = transport.value();
    @let city = trip?.destinationCityCode;
    <app-work-page
      *transloco="let t; prefix: 'driver.trip'"
      [heading]="city ? t('titleOf', { city: cities.of(city) }) : t('title')"
      [lists]="transport.request"
      [loaded]="trip !== undefined"
      [specificErrors]="loadErrors"
    >
      @if (trip) {
        <p class="help">{{ t('help') }}</p>
        <section class="card stop">
          <h2 class="card__title">{{ trip.parcels.length | counted: 'parcels' }}</h2>
          <app-parcel-lines [parcels]="trip.parcels" />
        </section>
      } @else {
        <app-no-transport />
      }
    </app-work-page>
  `,
  styleUrl: './transport.scss',
})
export class TripPage {
  protected readonly transport = inject(CurrentTransport);
  protected readonly cities = inject(CityNames);
  protected readonly loadErrors = LOAD_ERRORS;
}
