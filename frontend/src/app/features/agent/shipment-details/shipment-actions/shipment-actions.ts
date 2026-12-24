import { Component, computed, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { FINAL_STATUSES, Shipment } from '../../../../core/shipments/shipment.models';

/** What the agent can do with the shipment, or why there is nothing to do. */
@Component({
  selector: 'app-shipment-actions',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <p class="text">{{ t('agent.details.' + message()) }}</p>
      @if (canCancel()) {
        <button class="button button--danger" type="button" (click)="cancelRequested.emit()">
          {{ t('agent.cancel.action') }}
        </button>
      }
    </ng-container>
  `,
  styleUrl: './shipment-actions.scss',
})
export class ShipmentActions {
  readonly shipment = input.required<Shipment>();
  readonly cancelRequested = output();

  protected readonly canCancel = computed(() => this.shipment().allowedActions.includes('CANCEL'));
  protected readonly message = computed(() => {
    if (this.canCancel()) {
      return 'canCancel';
    }
    return FINAL_STATUSES.includes(this.shipment().status) ? 'final' : 'nothingToDo';
  });
}
