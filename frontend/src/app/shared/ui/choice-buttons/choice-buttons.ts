import { Component, input, model } from '@angular/core';

export interface Choice<T> {
  value: T;
  label: string;
}

/** A few choices side by side, to filter a page. One is always pressed. */
@Component({
  selector: 'app-choice-buttons',
  template: `
    <div role="group" [attr.aria-label]="label()">
      @for (choice of choices(); track choice.value) {
        <button
          type="button"
          [attr.aria-pressed]="choice.value === value()"
          (click)="value.set(choice.value)"
        >
          {{ choice.label }}
        </button>
      }
    </div>
  `,
  styleUrl: './choice-buttons.scss',
})
export class ChoiceButtons<T> {
  readonly label = input.required<string>();
  readonly choices = input.required<readonly Choice<T>[]>();
  readonly value = model.required<T>();
}
