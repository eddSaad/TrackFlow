import { Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { City } from '../../../../core/network/network.models';
import { placeKey } from '../../../../core/shipments/place-words';
import { CityNamePipe } from '../../../../shared/format/city-name.pipe';
import { LocalDateTimePipe } from '../../../../shared/format/locale-format.pipes';
import { Notice } from '../../../../shared/ui/notice/notice';
import { HistoryState } from '../shipment-history';

@Component({
  selector: 'app-history-card',
  imports: [CityNamePipe, LocalDateTimePipe, Notice, TranslocoDirective],
  templateUrl: './history-card.html',
  styleUrl: './history-card.scss',
})
export class HistoryCard {
  readonly state = input.required<HistoryState>();
  /** Another answer is on its way: there is no need to try again. */
  readonly waiting = input.required<boolean>();
  readonly cities = input.required<readonly City[]>();
  readonly retry = output();

  protected readonly placeKey = placeKey;
  protected readonly language = inject(LanguageService).current;
  protected readonly newestFirst = computed(() => {
    const state = this.state();
    return state.step === 'ready' ? [...state.events].reverse() : [];
  });
}
