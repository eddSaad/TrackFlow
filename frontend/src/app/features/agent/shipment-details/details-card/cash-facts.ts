import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Settlement, settlementKind } from '../../../../core/shipments/settlement';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';

/** What was paid for a shipment, and what is paid when the parcel goes back to its sender. */
@Component({
  selector: 'app-cash-facts',
  imports: [LocalNumberPipe, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <p>{{ t('agent.settlement.paid') }}</p>
      @if (shipment().settlement; as settlement) {
        @let amount = t('units.mad', { value: (settlement.amount | localNumber: language()) });
        <p>{{ t(textKey(settlement), { amount }) }}</p>
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: block;
      margin-block-start: 12px;
      font-weight: 600;
    }

    p {
      margin: 0;
    }
  `,
})
export class CashFacts {
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<Shipment>();

  protected textKey(settlement: Settlement): string {
    const step = this.shipment().givenBackAt ? 'finished' : 'waiting';
    return `agent.settlement.${step}.${settlementKind(settlement)}`;
  }
}
