import { Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { tap } from 'rxjs';
import { expectedAmountOf } from '../../../../core/http/expected-amount';
import { LanguageService } from '../../../../core/i18n/language.service';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ConfirmDialog } from '../../../../shared/ui/confirm-dialog/confirm-dialog';
import { cashTextKey, ConfirmedAction, SHIPMENT_ACTIONS } from '../shipment-action';

/** Asks before an action on a shipment, and says which cash changes hands. */
@Component({
  selector: 'app-action-dialog',
  imports: [ConfirmDialog, LocalNumberPipe, TranslocoDirective],
  templateUrl: './action-dialog.html',
  styleUrl: './action-dialog.scss',
})
export class ActionDialog {
  private readonly shipmentApi = inject(ShipmentApi);
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<Shipment>();
  readonly action = input.required<ConfirmedAction>();
  readonly done = output<Shipment>();
  /** Nothing was saved: the backend expects this amount. */
  readonly amountChanged = output<number>();
  readonly outdated = output();
  readonly closed = output();

  protected readonly settings = computed(() => SHIPMENT_ACTIONS[this.action()]);
  protected readonly texts = computed(() => `agent.${this.settings().texts}`);
  /** The person who takes the parcel, for the actions that check an ID card. */
  protected readonly person = computed(() => this.settings().person?.(this.shipment()) ?? '');
  protected readonly cash = computed(() => this.settings().cash?.(this.shipment()));
  protected readonly request = computed(() =>
    this.settings()
      .send(this.shipmentApi, this.shipment())
      .pipe(tap({ error: (error: unknown) => this.checkAmount(error) })),
  );

  protected textKey(name: string): string {
    return cashTextKey(this.action(), name, this.shipment());
  }

  private checkAmount(error: unknown): void {
    const expected = expectedAmountOf(error);
    if (expected !== null) {
      this.amountChanged.emit(expected);
    }
  }
}
