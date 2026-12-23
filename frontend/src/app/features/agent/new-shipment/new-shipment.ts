import { Component, inject, signal } from '@angular/core';
import { form, FormField, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { ApiError, toApiError } from '../../../core/http/api-error';
import { ShipmentApi } from '../../../core/shipments/shipment-api';
import { ID_TYPES, Shipment } from '../../../core/shipments/shipment.models';
import { ErrorNotice } from '../../../shared/ui/notice/error-notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { TextField } from '../../../shared/ui/text-field/text-field';
import { ShipmentCreated } from './shipment-created/shipment-created';
import { EMPTY_DRAFT, shipmentDraftSchema, toNewShipment } from './shipment-draft';
import { ShipmentSummary } from './shipment-summary/shipment-summary';

@Component({
  selector: 'app-new-shipment',
  imports: [
    ErrorNotice,
    FormField,
    FormRoot,
    PageHeader,
    ShipmentCreated,
    ShipmentSummary,
    TextField,
    TranslocoDirective,
  ],
  templateUrl: './new-shipment.html',
  styleUrl: './new-shipment.scss',
})
export class NewShipmentPage {
  private readonly shipmentApi = inject(ShipmentApi);

  protected readonly idTypes = ID_TYPES;
  protected readonly created = signal<Shipment | null>(null);
  protected readonly error = signal<ApiError | null>(null);

  protected readonly draft = signal(EMPTY_DRAFT);
  protected readonly shipmentForm = form(this.draft, shipmentDraftSchema, {
    submission: {
      action: () => this.create(),
      onInvalid: (field) => field().errorSummary()[0]?.fieldTree().focusBoundControl(),
    },
  });

  protected createAnother(): void {
    this.shipmentForm().reset(EMPTY_DRAFT);
    this.created.set(null);
  }

  private async create(): Promise<void> {
    this.error.set(null);
    try {
      this.created.set(await firstValueFrom(this.shipmentApi.create(toNewShipment(this.draft()))));
    } catch (error) {
      this.error.set(toCreationError(error));
    }
  }
}

// "Parcel not found" and "status already changed" make no sense for a shipment that does not exist.
function toCreationError(error: unknown): ApiError {
  const apiError = toApiError(error);
  return apiError === 'invalid' || apiError === 'unavailable' ? apiError : 'unexpected';
}
