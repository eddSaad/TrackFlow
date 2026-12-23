import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { LocalDayPipe, LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../shared/ui/icon/icon';
import { ShipmentDraft } from '../shipment-draft';

@Component({
  selector: 'app-shipment-summary',
  imports: [Icon, LocalDayPipe, LocalNumberPipe, TranslocoDirective],
  templateUrl: './shipment-summary.html',
  styleUrl: './shipment-summary.scss',
})
export class ShipmentSummary {
  readonly draft = input.required<ShipmentDraft>();

  protected readonly language = inject(LanguageService).current;
}
