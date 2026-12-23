import { Component, inject, input, linkedSignal } from '@angular/core';
import { form, FormField, FormRoot, requiredError, schema, validate } from '@angular/forms/signals';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';

const searchSchema = schema<{ trackingNumber: string }>((path) => {
  validate(path.trackingNumber, ({ value }) => (value().trim() ? null : requiredError()));
});

@Component({
  selector: 'app-shipment-search',
  imports: [FormField, FormRoot, TranslocoDirective],
  templateUrl: './shipment-search.html',
  styleUrl: './shipment-search.scss',
})
export class ShipmentSearch {
  private readonly router = inject(Router);

  readonly trackingNumber = input('');

  private readonly model = linkedSignal(() => ({ trackingNumber: this.trackingNumber() }));
  protected readonly searchForm = form(this.model, searchSchema, {
    submission: {
      action: () => this.open(),
      onInvalid: (field) => field.trackingNumber().focusBoundControl(),
    },
  });

  private async open(): Promise<void> {
    const trackingNumber = this.model().trackingNumber.trim().toUpperCase();
    await this.router.navigate(['/agent/shipments', trackingNumber]);
  }
}
