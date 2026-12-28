import { Component } from '@angular/core';
import { LanguageSwitcher } from '../language-switcher/language-switcher';
import { Logo } from '../logo/logo';

/** Top of the pages that work without a session. Its content is the link to another page. */
@Component({
  selector: 'app-public-header',
  imports: [LanguageSwitcher, Logo],
  template: `
    <header class="bar">
      <div class="bar__content">
        <app-logo class="bar__logo" />
        <div class="bar__links">
          <ng-content />
          <app-language-switcher />
        </div>
      </div>
    </header>
  `,
  styleUrl: './public-header.scss',
})
export class PublicHeader {}
