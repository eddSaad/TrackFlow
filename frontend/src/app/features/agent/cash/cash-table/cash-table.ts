import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CashMovement } from '../../../../core/payments/cash.models';
import { networkTime } from '../../../../core/time/network-time';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';

/** The movements of one day, in the order of the backend: the latest first. */
@Component({
  selector: 'app-cash-table',
  imports: [LocalNumberPipe, RouterLink, TranslocoDirective],
  templateUrl: './cash-table.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', './cash-table.scss'],
})
export class CashTable {
  protected readonly language = inject(LanguageService).current;

  readonly movements = input.required<readonly CashMovement[]>();

  protected timeOf({ occurredAt }: CashMovement): string {
    return networkTime(new Date(occurredAt));
  }

  /** The backend sends positive amounts: only the sign is added. */
  protected signedAmount({ type, amount }: CashMovement): number {
    return type === 'REFUND' ? -amount : amount;
  }
}
