import { Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { ConfirmDialog } from '../../../../shared/ui/confirm-dialog/confirm-dialog';
import { ConfirmedAction, SHIPMENT_ACTIONS } from '../shipment-action';

/** Asks before an action on a shipment. */
@Component({
  selector: 'app-action-dialog',
  imports: [ConfirmDialog, TranslocoDirective],
  template: `
    <app-confirm-dialog
      *transloco="let t; prefix: 'agent.' + settings().texts"
      [heading]="t('title', { person: person() })"
      [action]="t('action')"
      [closeLabel]="t('back')"
      [check]="settings().person ? t('check', { person: person() }) : undefined"
      [danger]="settings().danger ?? false"
      [request]="request()"
      [specificErrors]="{ forbidden: 'agent.' + settings().texts + '.forbidden' }"
      (done)="done.emit($event)"
      (outdated)="outdated.emit()"
      (closed)="closed.emit()"
    >
      <p class="text">{{ t('text') }}</p>
    </app-confirm-dialog>
  `,
  styles: '.text { margin: 0; }',
})
export class ActionDialog {
  private readonly shipmentApi = inject(ShipmentApi);

  readonly shipment = input.required<Shipment>();
  readonly action = input.required<ConfirmedAction>();
  readonly done = output<Shipment>();
  readonly outdated = output();
  readonly closed = output();

  protected readonly settings = computed(() => SHIPMENT_ACTIONS[this.action()]);
  /** The person who takes the parcel, for the actions that check an ID card. */
  protected readonly person = computed(() => this.settings().person?.(this.shipment()) ?? '');
  protected readonly request = computed(() =>
    this.settings().send(this.shipmentApi, this.shipment().trackingNumber),
  );
}
