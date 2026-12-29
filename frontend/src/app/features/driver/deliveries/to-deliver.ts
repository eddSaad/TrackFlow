import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ParcelToDeliver } from '../../../core/deliveries/driver.models';
import { LanguageService } from '../../../core/i18n/language.service';
import { LocalNumberPipe } from '../../../shared/format/locale-format.pipes';
import { DELIVERIES_URL } from '../driver-home';
import { TryBadge } from '../try-badge';

/** The parcels on the vehicle. Each card opens its parcel. */
@Component({
  selector: 'app-to-deliver',
  imports: [LocalNumberPipe, RouterLink, TranslocoDirective, TryBadge],
  template: `
    <ng-container *transloco="let t">
      @if (parcels().length === 0) {
        <p class="help">{{ t('driver.deliveries.toDeliver.empty') }}</p>
      } @else {
        <ul class="parcels">
          @for (parcel of parcels(); track parcel.trackingNumber) {
            <li>
              <a class="card parcel link" [routerLink]="[url, parcel.trackingNumber]">
                <bdi class="parcel__main">{{ parcel.streetAddress }}</bdi>
                <bdi>{{ parcel.recipient.name }}</bdi>
                <span class="parcel__more">
                  {{ t('units.kg', { value: parcel.weightKg | localNumber: language() }) }}
                </span>
                <app-try-badge [tryNumber]="parcel.tryNumber" />
              </a>
            </li>
          }
        </ul>
      }
    </ng-container>
  `,
  styleUrl: '../parcel-cards.scss',
  styles: `
    .link {
      padding: 14px 16px;
      color: inherit;
      text-decoration: none;
    }
  `,
})
export class ToDeliver {
  protected readonly language = inject(LanguageService).current;
  protected readonly url = DELIVERIES_URL;

  readonly parcels = input.required<readonly ParcelToDeliver[]>();
}
