import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ParcelSelection } from './parcel-selection';
import { Tick } from './tick';

/** Above a table and not in its header, which a phone does not show. */
@Component({
  selector: 'app-tick-all',
  imports: [Tick, TranslocoDirective],
  template: `
    <app-tick
      *transloco="let t"
      [label]="t('parcels.tickAll')"
      [ticked]="selection().allTicked()"
      [partly]="selection().someTicked()"
      (tickedChange)="selection().tickAll($event)"
    />
  `,
})
export class TickAll {
  readonly selection = input.required<ParcelSelection>();
}
