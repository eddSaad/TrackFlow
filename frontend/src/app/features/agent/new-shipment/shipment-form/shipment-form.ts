import {
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  linkedSignal,
  output,
  ResourceRef,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { form, FormRoot } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { switchMap, timer } from 'rxjs';
import { SessionStore } from '../../../../core/auth/session-store';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { expectedAmountOf } from '../../../../core/http/expected-amount';
import { valueOf } from '../../../../core/http/resource';
import { untilDestroyed } from '../../../../core/http/until-destroyed';
import { LanguageService } from '../../../../core/i18n/language.service';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { CreationResult, QuoteRequest } from '../../../../core/shipments/shipment.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../shared/ui/notice/notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { agenciesOf, AgentNetwork } from '../../form-sections/agent-network';
import { DestinationSection } from '../../form-sections/destination-section/destination-section';
import { FormSection } from '../../form-sections/form-section/form-section';
import { RecipientSection } from '../../form-sections/recipient-section/recipient-section';
import { focusFirstError } from '../../form-sections/section-drafts';
import { SenderSection } from '../../form-sections/sender-section/sender-section';
import { CashPayment } from './cash-payment/cash-payment';
import { PricePanel } from './price-panel/price-panel';
import { EMPTY_DRAFT, shipmentDraftSchema, toNewShipment, toQuoteRequest } from './shipment-draft';

const QUOTE_DELAY_MS = 400;

@Component({
  selector: 'app-shipment-form',
  imports: [
    CashPayment,
    DestinationSection,
    ErrorNotice,
    FormRoot,
    FormSection,
    LocalNumberPipe,
    Notice,
    PricePanel,
    RecipientSection,
    SenderSection,
    TextField,
    TranslocoDirective,
  ],
  templateUrl: './shipment-form.html',
  styleUrls: [
    '../../../../shared/forms/form.scss',
    '../../form-sections/form-layout.scss',
    './shipment-form.scss',
  ],
})
export class ShipmentForm {
  private readonly shipmentApi = inject(ShipmentApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly cashPayment = viewChild(CashPayment);
  protected readonly language = inject(LanguageService).current;

  readonly network = input.required<ResourceRef<AgentNetwork | undefined>>();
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
        onInvalid: () => {
          this.cashMissing.set(!this.cashReceived());
          focusFirstError(this.shipmentForm, this.shipmentForm.sender);
        },
      },
    },
  );

  protected readonly places = computed(() => valueOf(this.network()));
  protected readonly agencies = agenciesOf(computed(() => this.draft().destination.cityCode));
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
  protected readonly price = computed(() => valueOf(this.quote)?.price);

  /** Each new price needs a new tick. */
  protected readonly cashReceived = linkedSignal({ source: this.price, computation: () => false });
  protected readonly cashMissing = linkedSignal({
    source: () => [this.price(), this.cashReceived()],
    computation: () => false,
  });
  /** Total that the backend expects instead of the one that the agent confirmed. */
  protected readonly changedTotal = linkedSignal<QuoteRequest | undefined, number | null>({
    source: this.quoteRequest,
    computation: () => null,
  });

  private async create(): Promise<void> {
    const price = this.price();
    if (!price) {
      return;
    }
    if (!this.cashReceived()) {
      this.cashMissing.set(true);
      this.cashPayment()?.focus();
      return;
    }
    this.error.set(null);
    this.changedTotal.set(null);
    try {
      const shipment = toNewShipment(this.draft(), this.requestId, price.total);
      const request = this.shipmentApi.create(shipment);
      const result = await untilDestroyed(request, this.destroyRef);
      if (result) {
        this.created.emit(result);
      }
    } catch (error) {
      const expectedTotal = expectedAmountOf(error);
      if (expectedTotal === null) {
        this.error.set(toApiError(error));
      } else {
        this.changedTotal.set(expectedTotal);
        this.askForNewPrice();
      }
    }
  }

  private askForNewPrice(): void {
    this.quote.set(undefined); // a reload alone would keep the old price on the page
    this.quote.reload();
  }
}

function isSameQuote(a: QuoteRequest | undefined, b: QuoteRequest | undefined): boolean {
  return (
    a?.destinationAgencyId === b?.destinationAgencyId &&
    a?.deliveryMode === b?.deliveryMode &&
    a?.weightKg === b?.weightKg
  );
}
