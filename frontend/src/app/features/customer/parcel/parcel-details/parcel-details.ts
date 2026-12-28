import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import { CustomerShipment } from '../../../../core/shipments/customer-shipment.models';
import { settlementKind } from '../../../../core/shipments/settlement';
import { LocalNumberPipe, ShortDayOfPipe } from '../../../../shared/format/locale-format.pipes';
import { PriceLines } from '../../../../shared/ui/price-lines/price-lines';

@Component({
  selector: 'app-parcel-details',
  imports: [LocalNumberPipe, PriceLines, ShortDayOfPipe, TranslocoDirective],
  templateUrl: './parcel-details.html',
  styleUrls: ['../../../../shared/ui/lines.scss', './parcel-details.scss'],
})
export class ParcelDetails {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<CustomerShipment>();

  protected readonly kindOf = settlementKind;
}
