import { Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiError } from '../../../../core/http/api-error';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import { CustomerEvent } from '../../../../core/shipments/customer-shipment.models';
import { placeKey } from '../../../../core/shipments/place-words';
import { senderStatusKey } from '../../../../core/shipments/status-words';
import { LocalDateTimePipe } from '../../../../shared/format/locale-format.pipes';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';

/** Everything that happened to the parcel, latest first. An error here does not hide the parcel. */
@Component({
  selector: 'app-parcel-history',
  imports: [ErrorNotice, LocalDateTimePipe, TranslocoDirective],
  templateUrl: './parcel-history.html',
  styleUrl: './parcel-history.scss',
})
export class ParcelHistory {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly events = input.required<readonly CustomerEvent[]>();
  readonly loading = input.required<boolean>();
  readonly error = input.required<ApiError | null>();
  readonly reload = output();

  protected readonly placeKey = placeKey;
  protected readonly statusKey = senderStatusKey;
  protected readonly errors: SpecificErrors = {
    unavailable: 'customer.history.failed',
    unexpected: 'customer.history.failed',
  };
  protected readonly newestFirst = computed(() => [...this.events()].reverse());
}
