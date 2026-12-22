import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageSwitcher } from '../../../shared/ui/language-switcher/language-switcher';
import { Logo } from '../../../shared/ui/logo/logo';

@Component({
  selector: 'app-activate',
  imports: [LanguageSwitcher, Logo, RouterLink, TranslocoDirective],
  templateUrl: './activate.html',
})
export class Activate {}
