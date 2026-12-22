import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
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
  private readonly router = inject(Router);
  protected readonly session = inject(SessionStore);

  protected logOut(): void {
    this.session.clear();
    void this.router.navigateByUrl('/login');
  }
}
