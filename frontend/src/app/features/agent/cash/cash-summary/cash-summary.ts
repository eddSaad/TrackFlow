import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CashDay } from '../../../../core/payments/cash.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';

/** Totals of the day. They come from the backend. */
@Component({
  selector: 'app-cash-summary',
  imports: [LocalNumberPipe, TranslocoDirective],
  templateUrl: './cash-summary.html',
  styleUrls: ['../../../../shared/ui/lines.scss', './cash-summary.scss'],
})
export class CashSummary {
  protected readonly language = inject(LanguageService).current;

  readonly cash = input.required<CashDay>();
  /** The cash box is the one of the whole agency: the total of one agent is not in it. */
  readonly onlyMine = input.required<boolean>();
}
