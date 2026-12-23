import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Icon } from '../../../shared/ui/icon/icon';
import { LanguageSwitcher } from '../../../shared/ui/language-switcher/language-switcher';
import { Logo } from '../../../shared/ui/logo/logo';
import { CodeRequests } from './code-requests';
import { CodeStep } from './code-step/code-step';
import { EmailStep } from './email-step/email-step';

/** For a new staff account and for a forgotten password. */
@Component({
  selector: 'app-set-password',
  imports: [CodeStep, EmailStep, Icon, LanguageSwitcher, Logo, RouterLink, TranslocoDirective],
  providers: [CodeRequests],
  templateUrl: './set-password.html',
  styleUrl: './set-password.scss',
})
export class SetPassword {
  protected readonly requests = inject(CodeRequests);
  protected readonly step = signal<'email' | 'code' | 'done'>('email');
}
