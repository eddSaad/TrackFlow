import { Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ApiError } from '../../../core/http/api-error';
import { IconName } from '../icon/icons';
import { Notice, NoticeTone } from './notice';

const DISPLAY: Record<ApiError, { icon: IconName; tone: NoticeTone }> = {
  invalid: { icon: 'alert', tone: 'warning' },
  forbidden: { icon: 'alert', tone: 'warning' },
  notFound: { icon: 'search', tone: 'neutral' },
  conflict: { icon: 'back', tone: 'warning' },
  tooMany: { icon: 'alert', tone: 'warning' },
  unavailable: { icon: 'alert', tone: 'warning' },
  unexpected: { icon: 'alert', tone: 'warning' },
};

export type SpecificErrors = Partial<Record<ApiError, string>>;

@Component({
  selector: 'app-error-notice',
  imports: [Notice, TranslocoDirective],
  template: `
    <app-notice
      *transloco="let t; prefix: messages()"
      role="alert"
      [icon]="display().icon"
      [tone]="display().tone"
      [heading]="t('title')"
      [text]="t('text')"
    >
      <ng-content />
    </app-notice>
  `,
})
export class ErrorNotice {
  readonly error = input.required<ApiError>();
  /** Translation keys of the errors that need another text on this page. */
  readonly specific = input<SpecificErrors>({});

  protected readonly messages = computed(
    () => this.specific()[this.error()] ?? `apiErrors.${this.error()}`,
  );
  protected readonly display = computed(() => DISPLAY[this.error()]);
}
