import { Component, input } from '@angular/core';
import { FormField } from '@angular/forms/signals';
import { FieldControl } from '../../forms/field-control';
import { FieldMessages } from '../../forms/field-messages';
import { SelectOption } from '../select-field/select-field';

export interface Choice extends SelectOption {
  text?: string;
}

/** A few choices, shown as cards. They are native radio buttons, so the arrow keys work. */
@Component({
  selector: 'app-choice-field',
  imports: [FieldMessages, FormField],
  templateUrl: './choice-field.html',
  styleUrl: './choice-field.scss',
})
export class ChoiceField extends FieldControl {
  readonly choices = input.required<readonly Choice[]>();
}
