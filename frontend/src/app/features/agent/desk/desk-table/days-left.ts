import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { daysUntil } from '../../../../core/time/network-time';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalDayPipe } from '../../../../shared/format/locale-format.pipes';
import { Badge } from '../../../../shared/ui/badge/badge';

const FEW_DAYS = 3;

/** Time that the recipient still has to collect the parcel. */
@Component({
  selector: 'app-days-left',
  imports: [Badge, CountedPipe, LocalDayPipe, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'agent.desk.ready'">
      @if (days() < 0) {
        <app-badge tone="danger">{{ t('over') }}</app-badge>
      } @else {
        @let text = days() === 0 ? t('today') : t('left', { days: (days() | counted: 'days') });
        @if (few()) {
          <app-badge tone="warning">{{ text }}</app-badge>
        } @else {
          {{ text }}
        }
      }
      <span class="last">{{ t('lastDay', { day: (lastDay() | localDay: language()) }) }}</span>
    </ng-container>
  `,
  styles: `
    .last {
      display: block;
      color: var(--color-muted);
      font-size: 15px;
    }
  `,
})
export class DaysLeft {
  protected readonly language = inject(LanguageService).current;

  readonly lastDay = input.required<string>();

  protected readonly days = computed(() => daysUntil(this.lastDay()));
  protected readonly few = computed(() => this.days() <= FEW_DAYS);
}
