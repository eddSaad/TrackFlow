import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { City } from '../../../../core/network/network.models';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { CityNamePipe } from '../../../../shared/format/city-name.pipe';
import { LocalDayPipe, LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../shared/ui/icon/icon';
import { PriceLines } from '../../../../shared/ui/price-lines/price-lines';
import { CashFacts } from './cash-facts';

@Component({
  selector: 'app-details-card',
  imports: [
    CashFacts,
    CityNamePipe,
    Icon,
    LocalDayPipe,
    LocalNumberPipe,
    PriceLines,
    TranslocoDirective,
  ],
  templateUrl: './details-card.html',
  styleUrl: './details-card.scss',
})
export class DetailsCard {
  readonly shipment = input.required<Shipment>();
  readonly cities = input.required<readonly City[]>();

  protected readonly language = inject(LanguageService).current;
}
