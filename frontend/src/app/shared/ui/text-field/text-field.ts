import { booleanAttribute, Component, computed, input, signal } from '@angular/core';
import { FormField } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { FieldControl } from '../../forms/field-control';
import { FieldMessages } from '../../forms/field-messages';

@Component({
  selector: 'app-text-field',
  imports: [FieldMessages, FormField, TranslocoDirective],
  templateUrl: './text-field.html',
})
export class TextField extends FieldControl {
  readonly type = input<'text' | 'email' | 'tel' | 'date' | 'number' | 'password' | 'time'>('text');
  readonly autocomplete = input('off');
  /** For a text that is never written from right to left, such as an ID number. */
  readonly ltr = input(false, { transform: booleanAttribute });
  /** For a one-time code: large digits, and the keyboard with numbers on a phone. */
  readonly code = input(false, { transform: booleanAttribute });

  protected readonly passwordVisible = signal(false);
  protected readonly inputType = computed(() =>
    this.type() === 'password' && this.passwordVisible() ? 'text' : this.type(),
  );
  protected readonly direction = computed(() =>
    this.ltr() || this.code() || this.type() !== 'text' ? 'ltr' : null,
  );

  protected togglePassword(): void {
    this.passwordVisible.update((visible) => !visible);
  }
}
