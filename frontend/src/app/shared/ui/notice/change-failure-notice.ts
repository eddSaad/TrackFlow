import { Component, computed, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChangeFailure } from '../../../core/http/change-request';
import { ErrorNotice, SpecificErrors } from './error-notice';

/** Why a change was not saved. When the page is out of date, it offers to reload it. */
@Component({
  selector: 'app-change-failure-notice',
  imports: [ErrorNotice, TranslocoDirective],
  template: `
    <app-error-notice *transloco="let t" [error]="failure().error" [specific]="messages()">
      @if (failure().refusedParcels.length > 0) {
        <ul class="parcels">
          @for (number of failure().refusedParcels; track number) {
            <li>
              <span dir="ltr">{{ number }}</span>
            </li>
          }
        </ul>
      }
      @if (outdated()) {
        <button class="button button--secondary" type="button" (click)="reload.emit()">
          {{ t('parcels.reload') }}
        </button>
      }
    </app-error-notice>
  `,
  styles: `
    .parcels {
      margin: 0;
      padding-inline-start: 20px;
      font-family: var(--font-mono);
      font-weight: 600;
    }
  `,
})
export class ChangeFailureNotice {
  readonly failure = input.required<ChangeFailure>();
  readonly specific = input<SpecificErrors>({});
  readonly reload = output();

  protected readonly outdated = computed(() =>
    ['conflict', 'notFound'].includes(this.failure().error),
  );
  protected readonly messages = computed<SpecificErrors>(() =>
    this.failure().refusedParcels.length > 0
      ? { ...this.specific(), conflict: 'parcels.refused' }
      : this.specific(),
  );
}
