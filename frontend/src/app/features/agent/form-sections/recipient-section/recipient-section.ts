import { Component, input } from '@angular/core';
import { FieldTree } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { TextField } from '../../../../shared/ui/text-field/text-field';
import { FormSection } from '../form-section/form-section';
import { RecipientDraft } from '../section-drafts';

@Component({
  selector: 'app-recipient-section',
  imports: [FormSection, TextField, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'agent.create'">
      <app-form-section [heading]="t('recipient')" [hint]="t('recipientHint')">
        <div class="pair">
          <app-text-field
            inputId="recipient-name"
            [label]="t('fullName')"
            [field]="recipient().name"
          />
          <app-text-field
            inputId="recipient-phone"
            type="tel"
            [label]="t('phone')"
            [field]="recipient().phone"
          />
          <app-text-field
            inputId="recipient-email"
            type="email"
            [label]="t('email')"
            [field]="recipient().email"
          />
        </div>
      </app-form-section>
    </ng-container>
  `,
  styleUrl: '../../../../shared/forms/form.scss',
})
export class RecipientSection {
  readonly recipient = input.required<FieldTree<RecipientDraft>>();
}
