import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { FailedParcel } from '../../../core/deliveries/driver.models';

/** The parcels that were not delivered. The driver has nothing to do here: the dispatcher confirms them. */
@Component({
  selector: 'app-to-bring-back',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (parcels().length === 0) {
        <p class="help">{{ t('driver.deliveries.toBringBack.empty') }}</p>
      } @else {
        <p class="help">{{ t('driver.deliveries.toBringBack.help') }}</p>
        <ul class="parcels">
          @for (parcel of parcels(); track parcel.trackingNumber) {
            <li class="card parcel item">
              <span class="parcel__number" dir="ltr">{{ parcel.trackingNumber }}</span>
              <span class="parcel__main">{{ t('failureReasons.' + parcel.reason) }}</span>
              <span class="parcel__more">
                {{ t('driver.deliveries.toBringBack.next.' + parcel.next) }}
              </span>
            </li>
          }
        </ul>
      }
    </ng-container>
  `,
  styleUrl: '../parcel-cards.scss',
  styles: '.item { padding: 14px 16px; }',
})
export class ToBringBack {
  readonly parcels = input.required<readonly FailedParcel[]>();
}
