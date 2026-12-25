import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { daysUntil } from '../../../../core/time/network-time';
import { ShortDayPipe } from '../../../../shared/format/locale-format.pipes';
import { Badge } from '../../../../shared/ui/badge/badge';

/** The day promised to the recipient, and whether it is over. */
@Component({
  selector: 'app-expected-badge',
  imports: [Badge, ShortDayPipe, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'dispatcher.homes.expected'">
      @if (days() < 0) {
        <app-badge tone="danger">{{
          t('late', { day: (day() | shortDay: language()) })
        }}</app-badge>
      } @else if (days() === 0) {
        <app-badge tone="warning">{{ t('today') }}</app-badge>
      } @else {
        <app-badge tone="neutral">{{
          t('later', { day: (day() | shortDay: language()) })
        }}</app-badge>
      }
    </ng-container>
  `,
})
export class ExpectedBadge {
  protected readonly language = inject(LanguageService).current;

  readonly day = input.required<string>();

  protected readonly days = computed(() => daysUntil(this.day()));
}
