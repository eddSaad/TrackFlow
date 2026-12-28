import { Component, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { CodeDelay } from './code-delay';

/** Asks for a new code. The button shows how long to wait before it. */
@Component({
  selector: 'app-send-again',
  imports: [TranslocoDirective],
  template: `
    <button
      *transloco="let t; prefix: 'setPassword'"
      class="link-button"
      type="button"
      [disabled]="sending() || delay.secondsLeft() > 0"
      (click)="send.emit()"
    >
      {{ delay.secondsLeft() > 0 ? t('againIn', { seconds: delay.secondsLeft() }) : t('again') }}
    </button>
  `,
})
export class SendAgain {
  protected readonly delay = inject(CodeDelay);

  readonly sending = input.required<boolean>();
  readonly send = output();
}
