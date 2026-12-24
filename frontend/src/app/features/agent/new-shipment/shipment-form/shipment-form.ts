import {
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  output,
  ResourceRef,
  signal,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { switchMap, timer } from 'rxjs';
import { SessionStore } from '../../../../core/auth/session-store';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { valueOf } from '../../../../core/http/resource';
import { untilDestroyed } from '../../../../core/http/until-destroyed';
import { NetworkApi } from '../../../../core/network/network-api';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { CreationResult, QuoteRequest } from '../../../../core/shipments/shipment.models';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { DestinationSection } from './destination-section/destination-section';
import { FormSection } from './form-section/form-section';
import { PricePanel } from './price-panel/price-panel';
import { SenderSection } from './sender-section/sender-section';
import { EMPTY_DRAFT, shipmentDraftSchema, toNewShipment, toQuoteRequest } from './shipment-draft';
import { ShipmentNetwork } from './shipment-network';

const QUOTE_DELAY_MS = 400;

@Component({
  selector: 'app-shipment-form',
  imports: [
    DestinationSection,
    ErrorNotice,
    FormRoot,
    FormSection,
    PricePanel,
    SenderSection,
    TextField,
    TranslocoDirective,
  ],
  templateUrl: './shipment-form.html',
  styleUrls: ['../../../../shared/forms/form.scss', './shipment-form.scss'],
})
export class ShipmentForm {
  private readonly networkApi = inject(NetworkApi);
  private readonly shipmentApi = inject(ShipmentApi);
  private readonly destroyRef = inject(DestroyRef);

  readonly network = input.required<ResourceRef<ShipmentNetwork | undefined>>();
  readonly created = output<CreationResult>();

  /** One for the whole life of the form: a new try must never create a second shipment. */
  private readonly requestId = crypto.randomUUID();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'agent.create.otherName',
    unavailable: 'agent.create.unknownResult',
  };
  protected readonly error = signal<ApiError | null>(null);

  private readonly draft = signal(EMPTY_DRAFT);
  protected readonly shipmentForm = form(
    this.draft,
    shipmentDraftSchema(inject(SessionStore).agencyId),
    {
      submission: {
        action: () => this.create(),
        onInvalid: () => this.focusFirstError(),
      },
    },
  );

  protected readonly places = computed(() => valueOf(this.network()));
  protected readonly agencies = rxResource({
    params: () => this.draft().destination.cityCode || undefined,
    stream: ({ params }) => this.networkApi.activeAgencies(params),
  });
  protected readonly destination = computed(() =>
    valueOf(this.agencies)?.find(({ id }) => id === this.draft().destination.agencyId),
  );

  private readonly quoteRequest = computed(
    () => {
      const { destination, weight } = this.shipmentForm;
      const ready = destination.agencyId().valid() && weight().valid();
      return ready ? toQuoteRequest(this.draft()) : undefined;
    },
    { equal: isSameQuote },
  );
  /** A new request cancels the one before, and removes its price at once. */
  protected readonly quote = rxResource({
    params: () => this.quoteRequest(),
    stream: ({ params }) =>
      timer(QUOTE_DELAY_MS).pipe(switchMap(() => this.shipmentApi.quote(params))),
  });
  protected readonly hasPrice = computed(() => this.quote.hasValue());

  private async create(): Promise<void> {
    if (!this.hasPrice()) {
      return;
    }
    this.error.set(null);
    try {
      const request = this.shipmentApi.create(toNewShipment(this.draft(), this.requestId));
      const result = await untilDestroyed(request, this.destroyRef);
      if (result) {
        this.created.emit(result);
      }
    } catch (error) {
      this.error.set(toApiError(error));
    }
  }

  private focusFirstError(): void {
    const { sender } = this.shipmentForm;
    // The result of the search has no field of its own.
    const field = sender.customer().invalid()
      ? sender.idNumber
      : this.shipmentForm().errorSummary()[0]?.fieldTree;
    field?.().focusBoundControl();
  }
}

function isSameQuote(a: QuoteRequest | undefined, b: QuoteRequest | undefined): boolean {
  return (
    a?.destinationAgencyId === b?.destinationAgencyId &&
    a?.deliveryMode === b?.deliveryMode &&
    a?.weightKg === b?.weightKg
  );
}
