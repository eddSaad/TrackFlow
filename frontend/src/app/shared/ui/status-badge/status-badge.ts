import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ShipmentStatus } from '../../../core/shipments/shipment.models';
import { Badge } from '../badge/badge';
import { Icon } from '../icon/icon';
import { STATUS_DISPLAY } from './status-display';

@Component({
  selector: 'app-status-badge',
  imports: [Badge, Icon, TranslocoDirective],
  template: `
    <app-badge [tone]="display().tone">
      <app-icon [name]="display().icon" [size]="18" />
      <span *transloco="let t">{{ t(words() ?? 'statuses.' + status()) }}</span>
    </app-badge>
  `,
})
export class StatusBadge {
  readonly status = input.required<ShipmentStatus>();
  /** Translation key, for a page with its own words. */
  readonly words = input<string>();

  protected readonly display = computed(() => STATUS_DISPLAY[this.status()]);
}
