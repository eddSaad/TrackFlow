import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ParcelToTakeBack } from '../../../../core/shipments/customer-shipment.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { TakeBackNotice } from '../../take-back-notice';

const MAX_NOTICES = 3;

/** The parcels that wait for the customer: the first ones, then the number of the others. */
@Component({
  selector: 'app-take-back-list',
  imports: [CountedPipe, RouterLink, TakeBackNotice, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'customer.takeBack'">
      @for (parcel of first(); track parcel.trackingNumber) {
        <section class="card notice">
          <app-take-back-notice [agency]="parcel.agency" [settlement]="parcel.settlement">
            <a class="notice__link" [routerLink]="['/customer/shipments', parcel.trackingNumber]">
              {{ t('see') }}
              <span class="notice__number" dir="ltr">{{ parcel.trackingNumber }}</span>
            </a>
          </app-take-back-notice>
        </section>
      }
      @if (others() > 0) {
        <p class="others">{{ t('others', { parcels: (others() | counted: 'otherParcels') }) }}</p>
      }
    </ng-container>
  `,
  styleUrl: './take-back-list.scss',
})
export class TakeBackList {
  readonly parcels = input.required<readonly ParcelToTakeBack[]>();

  protected readonly first = computed(() => this.parcels().slice(0, MAX_NOTICES));
  protected readonly others = computed(() => this.parcels().length - this.first().length);
}
