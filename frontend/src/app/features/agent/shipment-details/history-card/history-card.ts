import { Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { LocalDateTimePipe } from '../../../../shared/format/locale-format.pipes';
import { Notice } from '../../../../shared/ui/notice/notice';
import { HistoryState } from '../shipment-history';

@Component({
  selector: 'app-history-card',
  imports: [LocalDateTimePipe, Notice, TranslocoDirective],
  templateUrl: './history-card.html',
  styleUrl: './history-card.scss',
})
export class HistoryCard {
  readonly state = input.required<HistoryState>();
  readonly retry = output();

  protected readonly language = inject(LanguageService).current;
  protected readonly newestFirst = computed(() => {
    const state = this.state();
    return state.step === 'ready' ? [...state.events].reverse() : [];
  });
}
