import { Component, input } from '@angular/core';
import { FormField } from '@angular/forms/signals';
import { FieldControl } from '../../forms/field-control';
import { FieldMessages } from '../../forms/field-messages';

export interface SelectOption {
  value: string;
  label: string;
  disabled?: boolean;
}

@Component({
  selector: 'app-select-field',
  imports: [FieldMessages, FormField],
  templateUrl: './select-field.html',
})
export class SelectField extends FieldControl {
  readonly options = input.required<readonly SelectOption[]>();
  /** Text of the empty choice. Without it, there is always a value. */
  readonly placeholder = input<string>();
}
