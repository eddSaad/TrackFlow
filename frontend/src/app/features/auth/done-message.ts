import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { FocusOnShow } from '../../shared/focus-on-show';
import { Icon } from '../../shared/ui/icon/icon';

/** Last step: everything is saved, and the user can log in. */
@Component({
  selector: 'app-done-message',
  imports: [FocusOnShow, Icon, RouterLink, TranslocoDirective],
  template: `
    <div class="done">
      <span class="done__icon"><app-icon name="check" [size]="28" /></span>
      <div>
        <h1 class="done__title" appFocusOnShow>{{ heading() }}</h1>
        <p class="done__text">{{ text() }}</p>
      </div>
    </div>
    <a *transloco="let t" class="button" routerLink="/login">{{ t('setPassword.login') }}</a>
  `,
  styleUrl: './done-message.scss',
})
export class DoneMessage {
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
}
