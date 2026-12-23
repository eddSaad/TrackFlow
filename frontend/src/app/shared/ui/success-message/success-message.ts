import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Icon } from '../icon/icon';

export interface Message {
  /** Translation key. */
  key: string;
  params: Record<string, string>;
}

/** Always in the page, even without a message: screen readers only announce a change of its content. */
@Component({
  selector: 'app-success-message',
  imports: [Icon, TranslocoDirective],
  template: `
    @if (message(); as current) {
      <p *transloco="let t" class="message">
        <app-icon name="check" />
        <span class="message__text">{{ t(current.key, current.params) }}</span>
      </p>
    }
  `,
  styleUrl: './success-message.scss',
  host: { role: 'status' },
})
export class SuccessMessage {
  readonly message = input.required<Message | null>();
}
