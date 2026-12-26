import { Component, model } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ChoiceButtons } from '../../../shared/ui/choice-buttons/choice-buttons';

/** All, active or deactivated. Null means all. */
@Component({
  selector: 'app-active-filter',
  imports: [ChoiceButtons, TranslocoDirective],
  template: `
    <app-choice-buttons
      *transloco="let t; prefix: 'admin.list'"
      [label]="t('state')"
      [choices]="[
        { value: null, label: t('all') },
        { value: true, label: t('active') },
        { value: false, label: t('deactivated') },
      ]"
      [(value)]="active"
    />
  `,
})
export class ActiveFilter {
  readonly active = model.required<boolean | null>();
}
