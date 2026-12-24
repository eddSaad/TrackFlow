import { Component, DestroyRef, inject, input, output, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { untilDestroyed } from '../../../../core/http/until-destroyed';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { Dialog } from '../../../../shared/ui/dialog/dialog';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';

/** Asks before canceling a shipment. */
@Component({
  selector: 'app-cancel-dialog',
  imports: [Dialog, ErrorNotice, TranslocoDirective],
  template: `
    <app-dialog
      *transloco="let t"
      [heading]="t('agent.cancel.title')"
      [closeLabel]="t('agent.cancel.back')"
      [busy]="canceling()"
      (closed)="closed.emit()"
    >
      <p class="text">{{ t('agent.cancel.text') }}</p>
      @if (error(); as apiError) {
        <app-error-notice dialogError [error]="apiError" [specific]="specificErrors">
          @if (apiError === 'conflict') {
            <button class="button button--secondary" type="button" (click)="outdated.emit()">
              {{ t('agent.details.reload') }}
            </button>
          }
        </app-error-notice>
      }
      <button
        dialogAction
        class="button button--danger"
        type="button"
        [disabled]="canceling()"
        (click)="confirm()"
      >
        @if (canceling()) {
          <span class="spinner" aria-hidden="true"></span>
        }
        {{ t('agent.cancel.action') }}
      </button>
    </app-dialog>
  `,
  styles: '.text { margin: 0; }',
})
export class CancelDialog {
  private readonly shipmentApi = inject(ShipmentApi);
  private readonly destroyRef = inject(DestroyRef);

  readonly trackingNumber = input.required<string>();
  readonly canceled = output<Shipment>();
  /** The shipment on the page is no longer the current one. */
  readonly outdated = output();
  readonly closed = output();

  protected readonly specificErrors: SpecificErrors = { forbidden: 'agent.cancel.forbidden' };
  protected readonly canceling = signal(false);
  protected readonly error = signal<ApiError | null>(null);

  protected async confirm(): Promise<void> {
    if (this.canceling()) {
      return;
    }
    this.canceling.set(true);
    this.error.set(null);
    try {
      const request = this.shipmentApi.cancel(this.trackingNumber());
      const shipment = await untilDestroyed(request, this.destroyRef);
      if (shipment) {
        this.canceled.emit(shipment);
      }
    } catch (error) {
      this.error.set(toApiError(error));
    } finally {
      this.canceling.set(false);
    }
  }
}
