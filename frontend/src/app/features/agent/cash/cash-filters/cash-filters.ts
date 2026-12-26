import { Component, input, linkedSignal, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { networkDay } from '../../../../core/time/network-time';
import { ChoiceButtons } from '../../../../shared/ui/choice-buttons/choice-buttons';
import { toCashDay } from '../cash-query';

@Component({
  selector: 'app-cash-filters',
  imports: [ChoiceButtons, TranslocoDirective],
  templateUrl: './cash-filters.html',
  styleUrl: './cash-filters.scss',
})
export class CashFilters {
  readonly day = input.required<string>();
  readonly onlyMine = input.required<boolean>();
  readonly dayChange = output<string>();
  readonly onlyMineChange = output<boolean>();

  protected readonly refused = linkedSignal({ source: this.day, computation: () => false });

  // A method, not a constant: the page can stay open after midnight.
  protected today(): string {
    return networkDay();
  }

  /** The browser shows no future day in its calendar, but one can still be typed. */
  protected choose(value: string): void {
    const day = toCashDay(value);
    this.refused.set(day === null);
    if (day) {
      this.dayChange.emit(day);
    }
  }
}
