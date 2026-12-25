import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LAST_TRY } from '../../core/deliveries/after-failure';
import { Badge, BadgeTone } from '../../shared/ui/badge/badge';

const TONES: BadgeTone[] = ['info', 'warning', 'danger'];

@Component({
  selector: 'app-try-badge',
  imports: [Badge, TranslocoDirective],
  template: `
    <app-badge *transloco="let t" [tone]="tone()">{{ t('driver.tries.' + step()) }}</app-badge>
  `,
})
export class TryBadge {
  readonly tryNumber = input.required<number>();

  protected readonly step = computed(() => Math.min(this.tryNumber(), LAST_TRY));
  protected readonly tone = computed(() => TONES[this.step() - 1]);
}
