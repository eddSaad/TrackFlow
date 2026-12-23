import { computed, Directive, input } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { toValidationMessage } from './validation-message';

/** What every form field has: a label, a hint and an error, linked together for screen readers. */
@Directive()
export abstract class FieldControl {
  readonly inputId = input.required<string>();
  readonly field = input.required<FieldTree<string>>();
  readonly label = input.required<string>();
  readonly hint = input<string>();

  protected readonly error = computed(() => {
    const state = this.field()();
    const error = state.touched() ? state.errors()[0] : undefined;
    return error ? toValidationMessage(error) : null;
  });

  protected readonly describedBy = computed(() => {
    const ids = [
      this.hint() ? `${this.inputId()}-hint` : '',
      this.error() ? `${this.inputId()}-error` : '',
    ];
    return ids.filter(Boolean).join(' ') || null;
  });
}
