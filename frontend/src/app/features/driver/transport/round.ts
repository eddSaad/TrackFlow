import { Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverStop } from '../../../core/deliveries/driver.models';
import { LanguageService } from '../../../core/i18n/language.service';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { RoundTimePipe } from '../../../shared/format/locale-format.pipes';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { LOAD_ERRORS } from '../driver-errors';
import { CurrentTransport } from './current-transport';
import { NoTransport } from './no-transport';
import { ParcelLines } from './parcel-lines';

const GROUPS = ['toLeave', 'left', 'toPickUp', 'taken'] as const;

/** The round of a van driver, to read only: the agencies tick the parcels. */
@Component({
  selector: 'app-round',
  imports: [CountedPipe, NoTransport, ParcelLines, RoundTimePipe, TranslocoDirective, WorkPage],
  providers: [CurrentTransport],
  template: `
    @let round = transport.value();
    @let time = round?.scheduledAt;
    <app-work-page
      *transloco="let t; prefix: 'driver.round'"
      [heading]="time ? t('titleOf', { time: (time | roundTime: language()) }) : t('title')"
      [lists]="transport.request"
      [loaded]="round !== undefined"
      [specificErrors]="loadErrors"
    >
      @if (round) {
        <p class="help">{{ t('help') }}</p>
        @for (stop of round.agencies; track stop.agencyId) {
          <section class="card stop">
            <h2 class="card__title">{{ stop.agencyName }}</h2>
            @for (group of groupsOf(stop); track group) {
              <div>
                <h3 class="stop__group">
                  {{ t('groups.' + group, { parcels: (stop[group].length | counted: 'parcels') }) }}
                </h3>
                <app-parcel-lines [parcels]="stop[group]" />
              </div>
            }
          </section>
        } @empty {
          <p class="help">{{ t('empty') }}</p>
        }
      } @else {
        <app-no-transport />
      }
    </app-work-page>
  `,
  styleUrl: './transport.scss',
})
export class RoundPage {
  protected readonly transport = inject(CurrentTransport);
  protected readonly language = inject(LanguageService).current;
  protected readonly loadErrors = LOAD_ERRORS;

  protected groupsOf(stop: DriverStop) {
    return GROUPS.filter((group) => stop[group].length > 0);
  }
}
