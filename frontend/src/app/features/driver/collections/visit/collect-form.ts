import {
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { form, FormRoot } from '@angular/forms/signals';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { switchMap, timer } from 'rxjs';
import { SessionStore } from '../../../../core/auth/session-store';
import { DriverCollectionApi } from '../../../../core/collections/driver-collection-api';
import {
  Collected,
  PlannedVisit,
  VisitFailure,
} from '../../../../core/collections/driver-collection.models';
import { MAX_WEIGHT_KG } from '../../../../core/deliveries/home-drivers';
import { ApiError, toApiError } from '../../../../core/http/api-error';
import { expectedAmountOf } from '../../../../core/http/expected-amount';
import { apiErrorOf, valueOf } from '../../../../core/http/resource';
import { untilDestroyed } from '../../../../core/http/until-destroyed';
import { LanguageService } from '../../../../core/i18n/language.service';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { parcelWeight } from '../../../../shared/forms/weight-rule';
import { Tick } from '../../../../shared/parcels/tick';
import { ErrorNotice } from '../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../shared/ui/notice/notice';
import { PriceLines } from '../../../../shared/ui/price-lines/price-lines';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { BottomAction } from '../../bottom-action';
import { VISIT_ERRORS } from '../../driver-errors';
import { COLLECTIONS_URL } from '../../driver-home';

const QUOTE_DELAY_MS = 400;

/** At the door: the ID card, the weight, the price of the backend, then the cash. */
@Component({
  selector: 'app-collect-form',
  imports: [
    BottomAction,
    ErrorNotice,
    FocusOnShow,
    FormRoot,
    LocalNumberPipe,
    Notice,
    PriceLines,
    RouterLink,
    TextField,
    Tick,
    TranslocoDirective,
  ],
  templateUrl: './collect-form.html',
  styleUrls: ['../../../../shared/ui/lines.scss', '../../pair.scss', './collect-form.scss'],
})
export class CollectForm {
  private readonly collectionApi = inject(DriverCollectionApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly driverType = inject(SessionStore).driverType;
  private readonly cardTick = viewChild<Tick>('cardTick');
  private readonly cashTick = viewChild<Tick>('cashTick');
  protected readonly language = inject(LanguageService).current;

  readonly visit = input.required<PlannedVisit>();
  readonly collected = output<Collected>();
  /** The driver cannot take the parcel. Empty when the page knows no reason. */
  readonly failed = output<VisitFailure | ''>();

  protected readonly listUrl = COLLECTIONS_URL;
  protected readonly errors = VISIT_ERRORS;

  private readonly onMotorbike = computed(() => this.driverType() === 'MOTORBIKE');
  protected readonly maxWeight = computed(() =>
    this.onMotorbike() ? MAX_WEIGHT_KG.MOTORBIKE : MAX_WEIGHT_KG.VAN,
  );
  private readonly draft = signal({ weight: '' });
  protected readonly collectForm = form(
    this.draft,
    ({ weight }) =>
      parcelWeight(weight, this.maxWeight, () =>
        this.onMotorbike() ? 'tooHeavyForMotorbike' : 'tooHeavy',
      ),
    { submission: { action: () => this.take() } },
  );
  /** Another driver, with a van, can still take the parcel. */
  protected readonly tooHeavy = computed(() =>
    this.collectForm
      .weight()
      .errors()
      .some(({ kind }) => kind === 'tooHeavyForMotorbike'),
  );

  private readonly weightKg = computed(() =>
    this.collectForm.weight().valid() ? Number(this.draft().weight) : undefined,
  );
  /** A new weight cancels the request before it, and removes its price at once. */
  protected readonly quote = rxResource({
    params: () => this.weightKg(),
    stream: ({ params }) =>
      timer(QUOTE_DELAY_MS).pipe(
        switchMap(() => this.collectionApi.quote(this.visit().id, params)),
      ),
  });
  protected readonly currentQuote = computed(() => valueOf(this.quote));
  protected readonly quoteError = computed(() => apiErrorOf(this.quote));

  protected readonly cardMatches = signal(false);
  protected readonly cardMissing = signal(false);
  /** Each new price needs a new tick. */
  protected readonly cashReceived = linkedSignal({
    source: this.currentQuote,
    computation: () => false,
  });
  protected readonly cashMissing = linkedSignal({
    source: () => [this.currentQuote(), this.cashReceived()],
    computation: () => false,
  });

  protected readonly sendError = linkedSignal<number | undefined, ApiError | null>({
    source: this.weightKg,
    computation: () => null,
  });
  /** Total that the backend expects instead of the one that the driver confirmed. */
  protected readonly changedTotal = linkedSignal<number | undefined, number | null>({
    source: this.weightKg,
    computation: () => null,
  });
  /** The visit was canceled, or given to another driver. */
  protected readonly gone = computed(() =>
    [this.quoteError(), this.sendError()].some(
      (error) => error === 'conflict' || error === 'notFound',
    ),
  );

  private async take(): Promise<void> {
    const weightKg = this.weightKg();
    const quote = this.currentQuote();
    if (weightKg === undefined || !quote || !this.checkTicks()) {
      return;
    }
    this.sendError.set(null);
    this.changedTotal.set(null);
    try {
      const request = this.collectionApi.collect(this.visit().id, {
        idChecked: true,
        weightKg,
        cashReceived: quote.price.total,
      });
      const parcel = await untilDestroyed(request, this.destroyRef);
      if (parcel) {
        this.collected.emit(parcel);
      }
    } catch (error) {
      const expectedTotal = expectedAmountOf(error);
      if (expectedTotal === null) {
        this.sendError.set(toApiError(error));
      } else {
        this.changedTotal.set(expectedTotal);
        this.quote.set(undefined); // a reload alone would keep the old price on the page
        this.quote.reload();
      }
    }
  }

  private checkTicks(): boolean {
    this.cardMissing.set(!this.cardMatches());
    this.cashMissing.set(!this.cashReceived());
    if (this.cardMissing()) {
      this.cardTick()?.focus();
    } else if (this.cashMissing()) {
      this.cashTick()?.focus();
    }
    return !this.cardMissing() && !this.cashMissing();
  }
}
