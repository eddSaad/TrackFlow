import { Component, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthPage } from '../auth-page/auth-page';
import { CodeDelay } from '../code-delay';
import { DoneMessage } from '../done-message';
import { CodeRequests } from './code-requests';
import { CodeStep } from './code-step/code-step';
import { EmailStep } from './email-step/email-step';

/** For a new staff account and for a forgotten password. */
@Component({
  selector: 'app-set-password',
  imports: [AuthPage, CodeStep, DoneMessage, EmailStep, TranslocoDirective],
  providers: [CodeDelay, CodeRequests],
  templateUrl: './set-password.html',
})
export class SetPassword {
  protected readonly step = signal<'email' | 'code' | 'done'>('email');
}
