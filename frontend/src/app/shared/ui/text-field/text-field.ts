import { Component, computed, input } from '@angular/core';
import { FieldTree, FormField } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { toValidationMessage } from '../../forms/validation-message';

/** Label, input, hint and error, linked together for screen readers. */
@Component({
  selector: 'app-text-field',
  imports: [FormField, TranslocoDirective],
  templateUrl: './text-field.html',
})
export class TextField {
  readonly inputId = input.required<string>();
  readonly field = input.required<FieldTree<string>>();
  readonly label = input.required<string>();
  readonly hint = input<string>();
  readonly type = input<'text' | 'email' | 'tel' | 'date' | 'number'>('text');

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
