import { Component, computed, DestroyRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { finalize } from 'rxjs';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { Shipment, ShipmentStatus } from '../../../../core/shipments/shipment.models';
import { NEXT_STATUSES } from '../../../../core/shipments/status-transitions';
import { Icon } from '../../../../shared/ui/icon/icon';
import { ErrorNotice } from '../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../shared/ui/notice/notice';
import { STATUS_DISPLAY } from '../../../../shared/ui/status-badge/status-display';

@Component({
  selector: 'app-status-update',
  imports: [ErrorNotice, Icon, Notice, TranslocoDirective],
  templateUrl: './status-update.html',
  styleUrl: './status-update.scss',
})
export class StatusUpdate {
  private readonly shipmentApi = inject(ShipmentApi);
  private readonly destroyRef = inject(DestroyRef);

  readonly shipment = input.required<Shipment>();
  readonly updated = output<Shipment>();
  readonly reload = output();

  protected readonly display = STATUS_DISPLAY;
  protected readonly nextStatuses = computed(() => NEXT_STATUSES[this.shipment().status]);
  protected readonly choice = signal<ShipmentStatus | null>(null);
  protected readonly saving = signal(false);
  protected readonly saved = signal(false);
  protected readonly error = signal<ApiError | null>(null);

  protected choose(status: ShipmentStatus): void {
    this.choice.set(status);
    this.saved.set(false);
    this.error.set(null);
  }

  protected confirm(): void {
    const status = this.choice();
    if (!status || this.saving()) {
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    this.shipmentApi
      .updateStatus(this.shipment().trackingNumber, status)
      .pipe(
        finalize(() => this.saving.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (shipment) => {
          this.choice.set(null);
          this.saved.set(true);
          this.updated.emit(shipment);
        },
        error: (error: unknown) => this.error.set(toApiError(error)),
      });
  }

  protected reloadShipment(): void {
    this.choice.set(null);
    this.error.set(null);
    this.reload.emit();
  }
}
