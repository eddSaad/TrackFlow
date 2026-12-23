import { Component, computed, input } from '@angular/core';
import { DIRECTIONAL_ICONS, IconName, ICONS } from './icons';

@Component({
  selector: 'app-icon',
  template: `
    <svg aria-hidden="true" viewBox="0 0 24 24" [attr.width]="size()" [attr.height]="size()">
      <path [attr.d]="path()" />
    </svg>
  `,
  styleUrl: './icon.scss',
  host: { '[class.directional]': 'directional()' },
})
export class Icon {
  readonly name = input.required<IconName>();
  readonly size = input(20);

  protected readonly path = computed(() => ICONS[this.name()]);
  protected readonly directional = computed(() => DIRECTIONAL_ICONS.includes(this.name()));
}
