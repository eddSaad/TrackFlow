import { Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthPage } from '../auth-page/auth-page';
import { CodeDelay } from '../code-delay';
import { DoneMessage } from '../done-message';
import { Activation } from './activation';
import { ActivationCodeStep } from './code-step/activation-code-step';
import { ContactStep } from './contact-step/contact-step';
import { IdentityStep } from './identity-step/identity-step';
import { PasswordStep } from './password-step/password-step';
import { StepList } from './step-list/step-list';

/** A customer known by an agency chooses the password of the account. */
@Component({
  selector: 'app-activate',
  imports: [
    ActivationCodeStep,
    AuthPage,
    ContactStep,
    DoneMessage,
    IdentityStep,
    PasswordStep,
    StepList,
    TranslocoDirective,
  ],
  providers: [Activation, CodeDelay],
  template: `
    <app-auth-page *transloco="let t; prefix: 'activate'">
      @let step = activation.step();
      @if (step === 'done') {
        <app-done-message [heading]="t('done.title')" [text]="t('done.text')" />
      } @else {
        <app-step-list [current]="step" />
        @switch (step) {
          @case ('identity') {
            <app-identity-step />
          }
          @case ('contact') {
            <app-contact-step />
          }
          @case ('code') {
            <app-activation-code-step />
          }
          @case ('password') {
            <app-password-step />
          }
        }
      }
    </app-auth-page>
  `,
})
export class Activate {
  protected readonly activation = inject(Activation);
}
