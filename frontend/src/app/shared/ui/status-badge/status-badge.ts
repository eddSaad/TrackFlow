import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ShipmentStatus } from '../../../core/shipments/shipment.models';
import { Icon } from '../icon/icon';
import { STATUS_DISPLAY } from './status-display';

@Component({
  selector: 'app-status-badge',
  imports: [Icon, TranslocoDirective],
  template: `
    <app-icon [name]="display().icon" [size]="18" />
    <span *transloco="let t">{{ t('statuses.' + status()) }}</span>
  `,
  styleUrl: './status-badge.scss',
  host: { '[class]': 'display().tone' },
})
export class StatusBadge {
  readonly status = input.required<ShipmentStatus>();

  protected readonly display = computed(() => STATUS_DISPLAY[this.status()]);
}
