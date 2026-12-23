import { Component, model } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

/** All, active or deactivated. Null means all. */
@Component({
  selector: 'app-active-filter',
  imports: [TranslocoDirective],
  template: `
    <div *transloco="let t; prefix: 'admin.list'" role="group" [attr.aria-label]="t('state')">
      @for (choice of choices; track choice.label) {
        <button
          type="button"
          [attr.aria-pressed]="choice.active === active()"
          (click)="active.set(choice.active)"
        >
          {{ t(choice.label) }}
        </button>
      }
    </div>
  `,
  styles: `
    div {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    button {
      min-block-size: 46px;
      padding-inline: 16px;
      border: 1px solid var(--color-field-border);
      border-radius: var(--radius-control);
      background: var(--color-surface);
      color: var(--color-ink);
      font-size: 15px;
      font-weight: 500;
      cursor: pointer;

      &[aria-pressed='true'] {
        border-color: var(--color-navy);
        background: var(--color-navy);
        color: var(--color-surface);
      }
    }
  `,
})
export class ActiveFilter {
  readonly active = model.required<boolean | null>();

  protected readonly choices = [
    { label: 'all', active: null },
    { label: 'active', active: true },
    { label: 'deactivated', active: false },
  ];
}
