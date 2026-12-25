import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { DeliveryTry } from '../../../../core/shipments/delivery.models';
import { ShipmentStatus } from '../../../../core/shipments/shipment.models';
import { LocalDateTimePipe } from '../../../../shared/format/locale-format.pipes';

/** Each time that a driver took the parcel to the home of the recipient. */
@Component({
  selector: 'app-tries-card',
  imports: [LocalDateTimePipe, TranslocoDirective],
  templateUrl: './tries-card.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', '../table-card.scss'],
})
export class TriesCard {
  protected readonly language = inject(LanguageService).current;

  readonly tries = input.required<readonly DeliveryTry[]>();

  protected readonly newestFirst = computed(() => [...this.tries()].reverse());

  /** The result has the same words as the status that it gave to the parcel. */
  protected statusAfter({ result }: DeliveryTry): ShipmentStatus {
    switch (result) {
      case 'DELIVERED':
        return 'DELIVERED';
      case 'FAILED':
        return 'DELIVERY_FAILED';
      default:
        return 'OUT_FOR_DELIVERY';
    }
  }
}
