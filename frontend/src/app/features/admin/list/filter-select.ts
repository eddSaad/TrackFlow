import { Component, input, model } from '@angular/core';
import { SelectOption } from '../../../shared/ui/select-field/select-field';

@Component({
  selector: 'app-filter-select',
  template: `
    <div class="field">
      <label [for]="inputId()">{{ label() }}</label>
      <select #select class="field__input" [id]="inputId()" (change)="value.set(select.value)">
        <option value="" [selected]="!value()">{{ all() }}</option>
        @for (option of options(); track option.value) {
          <option [value]="option.value" [selected]="option.value === value()">
            {{ option.label }}
          </option>
        }
      </select>
    </div>
  `,
})
export class FilterSelect {
  readonly inputId = input.required<string>();
  readonly label = input.required<string>();
  /** Text of the choice that filters nothing. Its value is empty. */
  readonly all = input.required<string>();
  readonly options = input.required<readonly SelectOption[]>();
  readonly value = model.required<string>();
}
