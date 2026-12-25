import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { CityNames } from '../../../core/network/city-names';
import { NextStep } from '../../../core/transports/transport.models';

/** Where a parcel goes next, so that the dispatcher knows where to put it. */
@Component({
  selector: 'app-put-with',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'dispatcher.arrivals.next'">
      {{ t(next().type, { city: cities.of(next().cityCode ?? ''), agency: next().agencyName }) }}
    </ng-container>
  `,
})
export class PutWith {
  protected readonly cities = inject(CityNames);

  readonly next = input.required<NextStep>();
}
