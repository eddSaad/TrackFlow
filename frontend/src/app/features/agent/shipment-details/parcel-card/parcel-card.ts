import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { LocalDayPipe, LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../shared/ui/icon/icon';

@Component({
  selector: 'app-parcel-card',
  imports: [Icon, LocalDayPipe, LocalNumberPipe, TranslocoDirective],
  templateUrl: './parcel-card.html',
  styleUrl: './parcel-card.scss',
})
export class ParcelCard {
  readonly shipment = input.required<Shipment>();

  protected readonly language = inject(LanguageService).current;
}
