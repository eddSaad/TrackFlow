import { Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Counter } from '../../../core/i18n/counter';
import { LanguageService } from '../../../core/i18n/language.service';
import { LocalNumberPipe } from '../../format/locale-format.pipes';
import { Icon } from '../icon/icon';

export interface Message {
  /** Translation key. */
  key: string;
  params: Record<string, string>;
  /** Number of parcels, for a text with {{parcels}}. */
  parcels?: number;
  /** Number of visits, for a text with {{visits}}. */
  visits?: number;
  /** In MAD, for a text with {{amount}}. */
  amount?: number;
}

/** Always in the page, even without a message: screen readers only announce a change of its content. */
@Component({
  selector: 'app-success-message',
  imports: [Icon, LocalNumberPipe, TranslocoDirective],
  template: `
    @if (message(); as current) {
      <p *transloco="let t" class="message">
        <app-icon name="check" />
        @let amount = t('units.mad', { value: (current.amount ?? 0 | localNumber: language()) });
        <span class="message__text">{{ t(current.key, { ...params(), amount }) }}</span>
      </p>
    }
  `,
  styleUrl: './success-message.scss',
  host: { role: 'status' },
})
export class SuccessMessage {
  private readonly counter = inject(Counter);
  protected readonly language = inject(LanguageService).current;

  readonly message = input.required<Message | null>();

  protected readonly params = computed(() => {
    const { params, parcels = 0, visits = 0 } = this.message() ?? {};
    return {
      ...params,
      parcels: this.counter.count(parcels, 'parcels'),
      visits: this.counter.count(visits, 'visits'),
    };
  });
}
