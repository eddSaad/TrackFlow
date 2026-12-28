import { Component, input, model } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

/** Previous and next page of a list. Nothing when there is only one page. */
@Component({
  selector: 'app-pages',
  imports: [TranslocoDirective],
  template: `
    @if (total() > 1 || page() > 1) {
      <nav *transloco="let t; prefix: 'pages'" class="pages" [attr.aria-label]="t('label')">
        <button
          class="button button--secondary"
          type="button"
          [disabled]="page() === 1"
          (click)="page.set(previousPage())"
        >
          {{ t('previous') }}
        </button>
        <span>{{ t('pageOf', { page: page(), total: total() }) }}</span>
        <button
          class="button button--secondary"
          type="button"
          [disabled]="page() >= total()"
          (click)="page.set(page() + 1)"
        >
          {{ t('next') }}
        </button>
      </nav>
    }
  `,
  styles: `
    .pages {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px 14px;
    }
  `,
})
export class Pages {
  /** The first page is 1. */
  readonly page = model.required<number>();
  readonly total = input.required<number>();

  /** The current number can be after the last page. */
  protected previousPage(): number {
    return Math.max(1, Math.min(this.page() - 1, this.total()));
  }
}
