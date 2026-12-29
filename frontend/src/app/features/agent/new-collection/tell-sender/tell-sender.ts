import { Component, computed, inject, input, ResourceRef } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf, valueOf } from '../../../../core/http/resource';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Quote } from '../../../../core/shipments/shipment.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ErrorNotice, SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { PriceLines } from '../../../../shared/ui/price-lines/price-lines';

/** What the agent says on the phone: the lowest price, and what the driver will ask. */
@Component({
  selector: 'app-tell-sender',
  imports: [ErrorNotice, LocalNumberPipe, PriceLines, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <h2 class="card__title">{{ t('agent.collections.tell.title') }}</h2>
      @if (error(); as apiError) {
        <app-error-notice [error]="apiError" [specific]="specificErrors">
          <button class="button button--secondary" type="button" (click)="quote().reload()">
            {{ t('agent.create.retry') }}
          </button>
        </app-error-notice>
      }
      <div class="price" role="status">
        @if (current(); as value) {
          <p class="price__from">
            {{ t('agent.collections.tell.from') }}
            <strong class="price__amount">
              {{ t('units.mad', { value: value.price.total | localNumber: language() }) }}
            </strong>
          </p>
          <p class="price__basis">{{ t('agent.collections.tell.basis') }}</p>
          <app-price-lines [price]="value.price" [distanceKm]="value.distanceKm" />
        } @else if (quote().isLoading()) {
          <p class="price__basis">{{ t('agent.collections.tell.loading') }}</p>
        } @else if (!error()) {
          <p class="price__basis">{{ t('agent.collections.tell.empty') }}</p>
        }
      </div>
      <ul class="rules">
        <li>{{ t('agent.collections.tell.weighed') }}</li>
        <li>{{ t('agent.collections.tell.prepare') }}</li>
        <li>{{ t('agent.collections.tell.noPayment') }}</li>
      </ul>
    </ng-container>
  `,
  styleUrl: './tell-sender.scss',
})
export class TellSender {
  protected readonly language = inject(LanguageService).current;

  readonly quote = input.required<ResourceRef<Quote | undefined>>();

  protected readonly specificErrors: SpecificErrors = { conflict: 'agent.price.agencyClosed' };
  protected readonly current = computed(() => valueOf(this.quote()));
  protected readonly error = computed(() => apiErrorOf(this.quote()));
}
