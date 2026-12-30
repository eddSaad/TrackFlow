import {
  Component,
  computed,
  ElementRef,
  inject,
  input,
  linkedSignal,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { DayNumber } from '../../../../core/statistics/statistics.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe, ShortDayPipe } from '../../../../shared/format/locale-format.pipes';
import { chartLines } from './scale';

/** Above this, there is no room for the number and the date of each bar. */
const MOST_WRITTEN_DAYS = 7;
const DAYS_BETWEEN_DATES = 7;

/** New parcels of each day, as bars or as a table with the same numbers. */
@Component({
  selector: 'app-days-chart',
  imports: [CountedPipe, LocalNumberPipe, ShortDayPipe, TranslocoDirective],
  templateUrl: './days-chart.html',
  styleUrls: ['../../../../shared/ui/table/table-look.scss', './days-chart.scss'],
})
export class DaysChart {
  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  protected readonly language = inject(LanguageService).current;

  /** Undefined while they load. */
  readonly days = input.required<readonly DayNumber[] | undefined>();

  protected readonly asTable = signal(false);
  /** The Tab key stops on one bar only: the arrows go to the others. */
  protected readonly reachable = linkedSignal(() => (this.days()?.length ?? 0) - 1);

  protected readonly crowded = computed(() => (this.days()?.length ?? 0) > MOST_WRITTEN_DAYS);
  protected readonly total = computed(() =>
    (this.days() ?? []).reduce((sum, { newParcels }) => sum + newParcels, 0),
  );
  protected readonly highest = computed(() =>
    (this.days() ?? []).reduce((best, day) => (day.newParcels > best.newParcels ? day : best)),
  );
  protected readonly lines = computed(() => chartLines(this.highest().newParcels));

  protected heightOf(value: number): number {
    return (value / this.lines().at(-1)!) * 100;
  }

  /** Counted from today, so that today always has its date. */
  protected hasDate(index: number, count: number): boolean {
    return !this.crowded() || (count - 1 - index) % DAYS_BETWEEN_DATES === 0;
  }

  protected move(event: KeyboardEvent, index: number, count: number): void {
    const forward = this.language() === 'ar' ? 'ArrowLeft' : 'ArrowRight';
    const backward = this.language() === 'ar' ? 'ArrowRight' : 'ArrowLeft';
    const target = { [forward]: index + 1, [backward]: index - 1, Home: 0, End: count - 1 }[
      event.key
    ];
    if (target === undefined) {
      return;
    }
    event.preventDefault();
    this.element.querySelectorAll<HTMLElement>('.bar')[target]?.focus();
  }
}
