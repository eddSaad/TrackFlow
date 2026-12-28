import { Component, computed, inject, input, ResourceRef } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf, valueOf } from '../../../../../core/http/resource';
import { LanguageService } from '../../../../../core/i18n/language.service';
import { Agency, City } from '../../../../../core/network/network.models';
import { Quote } from '../../../../../core/shipments/shipment.models';
import { CityNamePipe } from '../../../../../shared/format/city-name.pipe';
import { LocalDayPipe } from '../../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../../shared/ui/icon/icon';
import { ErrorNotice, SpecificErrors } from '../../../../../shared/ui/notice/error-notice';
import { PriceLines } from '../../../../../shared/ui/price-lines/price-lines';

/** Route, price and delivery date of the shipment being typed. */
@Component({
  selector: 'app-price-panel',
  imports: [CityNamePipe, ErrorNotice, Icon, LocalDayPipe, PriceLines, TranslocoDirective],
  templateUrl: './price-panel.html',
  styleUrl: './price-panel.scss',
})
export class PricePanel {
  readonly origin = input.required<Agency | undefined>();
  readonly destination = input.required<Agency | undefined>();
  readonly cities = input.required<readonly City[]>();
  readonly quote = input.required<ResourceRef<Quote | undefined>>();

  protected readonly specificErrors: SpecificErrors = { conflict: 'agent.price.agencyClosed' };
  protected readonly language = inject(LanguageService).current;
  protected readonly current = computed(() => valueOf(this.quote()));
  protected readonly error = computed(() => apiErrorOf(this.quote()));
}
