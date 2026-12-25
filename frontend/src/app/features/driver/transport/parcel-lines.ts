import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../core/i18n/language.service';
import { Parcel } from '../../../core/transports/parcel.models';
import { LocalNumberPipe } from '../../../shared/format/locale-format.pipes';

/** Parcels with their weight, to read only. */
@Component({
  selector: 'app-parcel-lines',
  imports: [LocalNumberPipe, TranslocoDirective],
  template: `
    <ul class="list" *transloco="let t">
      @for (parcel of parcels(); track parcel.trackingNumber) {
        <li class="list__item">
          <span class="list__number" dir="ltr">{{ parcel.trackingNumber }}</span>
          <span>{{ t('units.kg', { value: parcel.weightKg | localNumber: language() }) }}</span>
        </li>
      }
    </ul>
  `,
  styles: `
    .list {
      margin: 0;
      padding: 0;
      list-style: none;
    }

    .list__item {
      display: flex;
      justify-content: space-between;
      gap: 12px;
      padding-block: 8px;
      border-block-end: 1px solid var(--color-line);
    }

    .list__item:last-child {
      border: 0;
    }

    .list__number {
      font-family: var(--font-mono);
      font-size: 15px;
      font-weight: 600;
    }
  `,
})
export class ParcelLines {
  protected readonly language = inject(LanguageService).current;

  readonly parcels = input.required<readonly Parcel[]>();
}
