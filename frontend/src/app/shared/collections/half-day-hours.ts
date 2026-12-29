import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { HalfDay } from '../../core/collections/collection.models';

/** Such as "Morning, 9:00 to 13:00". */
@Component({
  selector: 'app-half-day-hours',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'collections'">
      @let texts = 'halfDays.' + halfDay();
      {{ t('halfDayHours', { halfDay: t(texts + '.label'), hours: t(texts + '.hours') }) }}
    </ng-container>
  `,
})
export class HalfDayHours {
  readonly halfDay = input.required<HalfDay>();
}
