import { Component, input } from '@angular/core';
import { LanguageSwitcher } from '../../../shared/ui/language-switcher/language-switcher';

@Component({
  selector: 'app-page-header',
  imports: [LanguageSwitcher],
  template: `
    <h1 class="heading">{{ heading() }}</h1>
    <app-language-switcher />
  `,
  styleUrl: './page-header.scss',
})
export class PageHeader {
  readonly heading = input.required<string>();
}
