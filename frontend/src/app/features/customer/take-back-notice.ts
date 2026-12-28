import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../core/i18n/language.service';
import { CityNames } from '../../core/network/city-names';
import { AgencyPlace } from '../../core/shipments/customer-shipment.models';
import { Settlement, settlementKind } from '../../core/shipments/settlement';
import { LocalNumberPipe } from '../../shared/format/locale-format.pipes';
import { Notice } from '../../shared/ui/notice/notice';

/** Where the sender takes back a parcel, and what to bring. */
@Component({
  selector: 'app-take-back-notice',
  imports: [LocalNumberPipe, Notice, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @let place = { agency: agency().agencyName, city: cities.of(agency().cityCode) };
      @let amount = t('units.mad', { value: (settlement().amount | localNumber: language()) });
      <app-notice
        icon="box"
        tone="warning"
        [heading]="t('customer.takeBack.title', place)"
        [text]="t('customer.takeBack.' + kind(), { amount })"
      >
        <ng-content />
      </app-notice>
    </ng-container>
  `,
})
export class TakeBackNotice {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly agency = input.required<AgencyPlace>();
  readonly settlement = input.required<Settlement>();

  protected readonly kind = computed(() => settlementKind(this.settlement()));
}
