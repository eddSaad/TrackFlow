import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { MoveReason } from '../../core/transports/parcel.models';
import { Badge, BadgeTone } from '../ui/badge/badge';

const TONES: Record<MoveReason, BadgeTone> = {
  DELIVERY: 'info',
  RETURN: 'warning',
  CANCELED: 'neutral',
};

@Component({
  selector: 'app-reason-badge',
  imports: [Badge, TranslocoDirective],
  template: `
    <app-badge *transloco="let t" [tone]="tone()">{{ t('parcels.reasons.' + reason()) }}</app-badge>
  `,
})
export class ReasonBadge {
  readonly reason = input.required<MoveReason>();

  protected readonly tone = computed(() => TONES[this.reason()]);
}
