import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { injectLogOut } from '../../../core/auth/log-out';
import { SessionStore } from '../../../core/auth/session-store';
import { Icon } from '../../../shared/ui/icon/icon';
import { LanguageSwitcher } from '../../../shared/ui/language-switcher/language-switcher';
import { Logo } from '../../../shared/ui/logo/logo';

@Component({
  selector: 'app-customer-layout',
  imports: [
    Icon,
    LanguageSwitcher,
    Logo,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
    TranslocoDirective,
  ],
  templateUrl: './customer-layout.html',
  styleUrl: './customer-layout.scss',
})
export class CustomerLayout {
  protected readonly session = inject(SessionStore);
  protected readonly logOut = injectLogOut();
}
