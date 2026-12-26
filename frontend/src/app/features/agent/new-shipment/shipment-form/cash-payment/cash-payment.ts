import { Component, inject, input, model, viewChild } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../../core/i18n/language.service';
import { LocalNumberPipe } from '../../../../../shared/format/locale-format.pipes';
import { Tick } from '../../../../../shared/parcels/tick';

/** The agent confirms the cash before the shipment is created. */
@Component({
  selector: 'app-cash-payment',
  imports: [LocalNumberPipe, Tick, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'agent.payment'">
      <h2 class="card__title">{{ t('title') }}</h2>
      <p class="rule">{{ t('rule') }}</p>
      <ng-container *transloco="let all">
        @let amount = all('units.mad', { value: (total() | localNumber: language()) });
        <app-tick
          [label]="t('received', { amount })"
          [ticked]="received()"
          [errorId]="missing() ? 'cash-received-error' : undefined"
          (tickedChange)="received.set($event)"
        />
      </ng-container>
      @if (missing()) {
        <p id="cash-received-error" class="field__error" role="alert">{{ t('missing') }}</p>
      }
    </ng-container>
  `,
  styleUrl: './cash-payment.scss',
})
export class CashPayment {
  private readonly tick = viewChild(Tick);
  protected readonly language = inject(LanguageService).current;

  readonly total = input.required<number>();
  readonly received = model.required<boolean>();
  /** True after a try to create the shipment without the tick. */
  readonly missing = input.required<boolean>();

  focus(): void {
    this.tick()?.focus();
  }
}
