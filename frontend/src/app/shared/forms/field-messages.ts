import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ValidationMessage } from './validation-message';

/** Hint and error of a field. Their ids are the ones that FieldControl gives to aria-describedby. */
@Component({
  selector: 'app-field-messages',
  imports: [TranslocoDirective],
  templateUrl: './field-messages.html',
  styles: ':host { display: contents; }',
})
export class FieldMessages {
  readonly inputId = input.required<string>();
  readonly hint = input<string>();
  readonly error = input.required<ValidationMessage | null>();
}
