import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../core/i18n/language.service';
import { Price } from '../../../core/shipments/shipment.models';
import { LocalNumberPipe } from '../../../shared/format/locale-format.pipes';

/** Each part of a price, then the total. The amounts come from the backend. */
@Component({
  selector: 'app-price-lines',
  imports: [LocalNumberPipe, TranslocoDirective],
  templateUrl: './price-lines.html',
  styleUrls: ['../../../shared/ui/lines.scss', './price-lines.scss'],
})
export class PriceLines {
  readonly price = input.required<Price>();
  readonly distanceKm = input.required<number>();

  protected readonly language = inject(LanguageService).current;
}
