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
import { SessionStore } from '../../../../core/auth/session-store';
import { AgentCollectionApi } from '../../../../core/collections/agent-collection-api';
import { Collection } from '../../../../core/collections/collection.models';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { valueOf } from '../../../../core/http/resource';
import { untilDestroyed } from '../../../../core/http/until-destroyed';
import { LanguageService } from '../../../../core/i18n/language.service';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { QuoteRequest } from '../../../../core/shipments/shipment.models';
import { CityNamePipe } from '../../../../shared/format/city-name.pipe';
import { ChoiceField } from '../../../../shared/ui/choice-field/choice-field';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { VisitFields } from '../../collections/visit-fields/visit-fields';
import { agenciesOf, AgentNetwork } from '../../form-sections/agent-network';
import { DestinationSection } from '../../form-sections/destination-section/destination-section';
import { FormSection } from '../../form-sections/form-section/form-section';
import { RecipientSection } from '../../form-sections/recipient-section/recipient-section';
import { focusFirstError } from '../../form-sections/section-drafts';
import { SenderSection } from '../../form-sections/sender-section/sender-section';
import { TellSender } from '../tell-sender/tell-sender';
import {
  collectionDraftSchema,
  EMPTY_COLLECTION,
  toLowestQuote,
  toNewCollection,
  WEIGHT_CLASSES,
} from './collection-draft';

@Component({
  selector: 'app-collection-form',
  imports: [
    ChoiceField,
    CityNamePipe,
    DestinationSection,
    ErrorNotice,
    FormRoot,
    FormSection,
    RecipientSection,
    SenderSection,
    TellSender,
    TextField,
    TranslocoDirective,
    VisitFields,
  ],
  templateUrl: './collection-form.html',
  styleUrl: '../../form-sections/form-layout.scss',
})
export class CollectionForm {
  private readonly collectionApi = inject(AgentCollectionApi);
  private readonly shipmentApi = inject(ShipmentApi);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly language = inject(LanguageService).current;

  readonly network = input.required<ResourceRef<AgentNetwork | undefined>>();
  readonly created = output<Collection>();

  /** One for the whole life of the form: a new try must never record a second collection. */
  private readonly requestId = crypto.randomUUID();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'agent.collections.form.refused',
    invalid: 'agent.collections.form.invalid',
    unavailable: 'agent.collections.form.unknownResult',
  };
  protected readonly error = signal<ApiError | null>(null);
  protected readonly now = signal(new Date());

  private readonly draft = signal(EMPTY_COLLECTION);
  protected readonly collectionForm = form(
    this.draft,
    collectionDraftSchema(inject(SessionStore).agencyId, this.now),
    {
      submission: {
        action: () => this.create(),
        onInvalid: () => focusFirstError(this.collectionForm, this.collectionForm.sender),
      },
    },
  );

  protected readonly places = computed(() => valueOf(this.network()));
  protected readonly agencies = agenciesOf(computed(() => this.draft().destination.cityCode));

  private readonly quoteRequest = computed(
    () =>
      this.collectionForm.destination.agencyId().valid()
        ? toLowestQuote(this.draft().destination)
        : undefined,
    { equal: isSameQuote },
  );
  protected readonly quote = rxResource({
    params: () => this.quoteRequest(),
    stream: ({ params }) => this.shipmentApi.quote(params),
  });

  protected weightChoices(t: (key: string) => string) {
    return WEIGHT_CLASSES.map((value) => ({
      value,
      label: t(`collections.weights.${value}`),
      text: t(`agent.collections.form.${value === 'upTo20' ? 'motorbikeText' : 'vanText'}`),
    }));
  }

  private async create(): Promise<void> {
    this.error.set(null);
    try {
      const request = this.collectionApi.create(toNewCollection(this.draft(), this.requestId));
      const collection = await untilDestroyed(request, this.destroyRef);
      if (collection) {
        this.created.emit(collection);
      }
    } catch (error) {
      this.error.set(toApiError(error));
      this.now.set(new Date());
    }
  }
}

function isSameQuote(a: QuoteRequest | undefined, b: QuoteRequest | undefined): boolean {
  return a?.destinationAgencyId === b?.destinationAgencyId && a?.deliveryMode === b?.deliveryMode;
}
