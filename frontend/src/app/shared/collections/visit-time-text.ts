import { booleanAttribute, Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { VisitTime } from '../../core/collections/collection.models';
import { LanguageService } from '../../core/i18n/language.service';
import { LocalDayPipe } from '../format/locale-format.pipes';
import { Badge } from '../ui/badge/badge';
import { HalfDayHours } from './half-day-hours';

/** Day and half-day of a visit, with its hours. */
@Component({
  selector: 'app-visit-time-text',
  imports: [Badge, HalfDayHours, LocalDayPipe, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'collections'">
      {{ visit().visitDay | localDay: language() : 'long' }}
      <app-half-day-hours class="half-day" [halfDay]="visit().halfDay" />
      @if (late()) {
        <app-badge tone="danger">{{ t('late') }}</app-badge>
      }
    </ng-container>
  `,
  styles: `
    .half-day {
      display: block;
      color: var(--color-muted);
      font-size: 15px;
    }
  `,
})
export class VisitTimeText {
  protected readonly language = inject(LanguageService).current;

  readonly visit = input.required<VisitTime>();
  /** The half-day is over, and the visit is not done. */
  readonly late = input(false, { transform: booleanAttribute });
}
