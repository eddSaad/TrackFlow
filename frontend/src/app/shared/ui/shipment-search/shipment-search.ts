import { booleanAttribute, Component, inject, input, linkedSignal, output } from '@angular/core';
import { form, FormField, FormRoot, requiredError, schema, validate } from '@angular/forms/signals';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';

const searchSchema = schema<{ trackingNumber: string }>((path) => {
  validate(path.trackingNumber, ({ value }) => (value().trim() ? null : requiredError()));
});

/** Without spaces and in capital letters, as the backend writes it. */
export function toTrackingNumber(text = ''): string {
  return text.replace(/\s/g, '').toUpperCase();
}

/** Opens the page of a tracking number. */
@Component({
  selector: 'app-shipment-search',
  imports: [FormField, FormRoot, TranslocoDirective],
  templateUrl: './shipment-search.html',
  styleUrl: './shipment-search.scss',
  host: { '[class.on-navy]': 'onNavy()' },
})
export class ShipmentSearch {
  private readonly router = inject(Router);

  /** The number is added to it. */
  readonly pageUrl = input.required<string>();
  readonly trackingNumber = input('');
  /** For a navy background. */
  readonly onNavy = input(false, { transform: booleanAttribute });
  /** The number of the current page was asked again: its address does not change. */
  readonly again = output();

  private readonly model = linkedSignal(() => ({ trackingNumber: this.trackingNumber() }));
  protected readonly searchForm = form(this.model, searchSchema, {
    submission: {
      action: () => this.open(),
      onInvalid: (field) => field.trackingNumber().focusBoundControl(),
    },
  });

  private async open(): Promise<void> {
    const trackingNumber = toTrackingNumber(this.model().trackingNumber);
    if (trackingNumber === this.trackingNumber()) {
      this.again.emit();
    } else {
      await this.router.navigate([this.pageUrl(), trackingNumber]);
    }
  }
}
