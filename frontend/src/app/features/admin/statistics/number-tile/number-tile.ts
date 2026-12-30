import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

/** One number of the period, with what it counts. The content replaces it when it could not be loaded. */
@Component({
  selector: 'app-number-tile',
  imports: [TranslocoDirective],
  template: `
    <h2 class="label">{{ label() }}</h2>
    @if (failed()) {
      <div class="failure">
        <ng-content>
          <ng-container *transloco="let t">{{ t('admin.statistics.notAvailable') }}</ng-container>
        </ng-content>
      </div>
    } @else {
      <p class="value">{{ value() ?? '…' }}</p>
    }
    <p class="hint">{{ hint() }}</p>
  `,
  styleUrl: './number-tile.scss',
  host: { class: 'card' },
})
export class NumberTile {
  readonly label = input.required<string>();
  readonly hint = input.required<string>();
  /** Undefined while it loads. */
  readonly value = input.required<string | undefined>();
  readonly failed = input.required<boolean>();
}
