import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { PublicHeader } from '../../../shared/ui/public-header/public-header';

/** A page in a few steps that ends with the login. Its content is the current step. */
@Component({
  selector: 'app-auth-page',
  imports: [PublicHeader, RouterLink, TranslocoDirective],
  template: `
    <app-public-header>
      <a *transloco="let t" routerLink="/login">{{ t('setPassword.back') }}</a>
    </app-public-header>
    <main class="main">
      <section class="card main__card">
        <ng-content />
      </section>
    </main>
  `,
  styleUrl: './auth-page.scss',
})
export class AuthPage {}
