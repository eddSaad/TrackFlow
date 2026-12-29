import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Icon } from '../../shared/ui/icon/icon';

/** Buttons to call the person and to open the map. */
@Component({
  selector: 'app-contact-links',
  imports: [Icon, TranslocoDirective],
  template: `
    <div class="pair" *transloco="let t; prefix: 'driver.parcel'">
      <a class="button button--secondary" [href]="phoneUrl()">
        <app-icon name="phone" />
        {{ t('call') }}
      </a>
      <a
        class="button button--secondary"
        target="_blank"
        rel="noopener noreferrer"
        [href]="mapUrl()"
      >
        <app-icon name="pin" />
        {{ t('map') }}
      </a>
    </div>
  `,
  styleUrl: './pair.scss',
  styles: ':host { align-self: stretch; }',
})
export class ContactLinks {
  readonly phone = input.required<string>();
  readonly address = input.required<string>();
  readonly city = input.required<string>();

  protected readonly phoneUrl = computed(() => `tel:${this.phone().replace(/[^\d+]/g, '')}`);
  /** Only the place: the name of the person must not leave the application. */
  protected readonly mapUrl = computed(() => {
    const place = encodeURIComponent(`${this.address()}, ${this.city()}`);
    return `https://www.google.com/maps/search/?api=1&query=${place}`;
  });
}
