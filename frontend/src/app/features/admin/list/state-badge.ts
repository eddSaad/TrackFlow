import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { StaffState } from '../../../core/staff/staff.models';
import { Badge, BadgeTone } from '../../../shared/ui/badge/badge';

const TONES: Record<StaffState, BadgeTone> = {
  ACTIVE: 'success',
  INVITED: 'warning',
  DEACTIVATED: 'neutral',
};

@Component({
  selector: 'app-state-badge',
  imports: [Badge, TranslocoDirective],
  template: `
    <app-badge *transloco="let t" [tone]="tone()">{{ t('admin.states.' + state()) }}</app-badge>
  `,
})
export class StateBadge {
  readonly state = input.required<StaffState>();

  protected readonly tone = computed(() => TONES[this.state()]);
}
