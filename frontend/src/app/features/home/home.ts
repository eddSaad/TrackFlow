import { Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { injectLogOut } from '../../core/auth/log-out';
import { SessionStore } from '../../core/auth/session-store';
import { LanguageSwitcher } from '../../shared/ui/language-switcher/language-switcher';
import { Logo } from '../../shared/ui/logo/logo';

@Component({
  selector: 'app-home',
  imports: [LanguageSwitcher, Logo, TranslocoDirective],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  protected readonly session = inject(SessionStore);
  protected readonly logOut = injectLogOut();
}
