import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import {
  CustomerEvent,
  CustomerShipment,
} from '../../../../core/shipments/customer-shipment.models';
import { ShortDayOfPipe } from '../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../shared/ui/icon/icon';
import { stepsOf } from './steps-of';

@Component({
  selector: 'app-parcel-steps',
  imports: [Icon, ShortDayOfPipe, TranslocoDirective],
  template: `
    <ol *transloco="let t; prefix: 'customer.steps'" class="steps" [attr.aria-label]="t('label')">
      @for (step of steps(); track step.name) {
        <li
          class="steps__item"
          [class]="step.state"
          [attr.aria-current]="step.state === 'current' ? 'step' : null"
        >
          <span class="steps__mark">
            @if (step.state === 'done' || (step.state === 'current' && $last)) {
              <app-icon name="check" [size]="16" />
            }
          </span>
          <span class="steps__text">
            <span class="steps__name">{{ t(step.name, { city: city() }) }}</span>
            @if (step.at; as at) {
              <span class="steps__date">{{ at | shortDayOf: language() }}</span>
            }
          </span>
        </li>
      }
    </ol>
  `,
  styleUrl: './parcel-steps.scss',
})
export class ParcelSteps {
  private readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<CustomerShipment>();
  readonly events = input.required<readonly CustomerEvent[]>();

  protected readonly steps = computed(() => stepsOf(this.shipment(), this.events()));
  protected readonly city = computed(() => this.cities.of(this.shipment().destination.cityCode));
}
