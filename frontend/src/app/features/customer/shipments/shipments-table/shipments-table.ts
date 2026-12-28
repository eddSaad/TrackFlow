import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import { SentShipment } from '../../../../core/shipments/customer-shipment.models';
import { senderStatusKey } from '../../../../core/shipments/status-words';
import { ShortDayOfPipe, ShortDayPipe } from '../../../../shared/format/locale-format.pipes';
import { StatusBadge } from '../../../../shared/ui/status-badge/status-badge';
import { shipmentDate } from './shipment-date';

@Component({
  selector: 'app-shipments-table',
  imports: [RouterLink, ShortDayOfPipe, ShortDayPipe, StatusBadge, TranslocoDirective],
  templateUrl: './shipments-table.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', './shipments-table.scss'],
})
export class ShipmentsTable {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly shipments = input.required<readonly SentShipment[]>();
  /** Another page is on its way. */
  readonly busy = input.required<boolean>();

  protected readonly statusKey = senderStatusKey;
  protected readonly dateOf = shipmentDate;
}
