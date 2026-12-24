import { Component, input } from '@angular/core';

/** A titled part of a long form. */
@Component({
  selector: 'app-form-section',
  template: `
    <div>
      <h2 class="card__title">{{ heading() }}</h2>
      @if (hint(); as text) {
        <p class="hint">{{ text }}</p>
      }
    </div>
    <ng-content />
  `,
  styleUrl: './form-section.scss',
  host: { role: 'group', '[attr.aria-label]': 'heading()' },
})
export class FormSection {
  readonly heading = input.required<string>();
  readonly hint = input<string>();
}
