import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Badge } from '../ui/badge/badge';

/** A parcel on the road is with its driver, or missing once the driver is back without it. */
@Component({
  selector: 'app-missing-badge',
  imports: [Badge, TranslocoDirective],
  template: `
    <app-badge *transloco="let t" [tone]="missing() ? 'danger' : 'info'">
      {{ t(missing() ? 'parcels.missing' : 'parcels.withDriver') }}
    </app-badge>
  `,
})
export class MissingBadge {
  readonly missing = input.required<boolean>();
}
