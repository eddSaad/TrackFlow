import { Component, computed, inject, input } from '@angular/core';
import { panelId, tabId, Tabs } from './tabs';

/** One tab. Its content is its text; `details` is a second line. */
@Component({
  selector: 'app-tab',
  template: `
    <button
      class="tab"
      type="button"
      role="tab"
      [id]="id()"
      [attr.aria-controls]="controls()"
      [attr.aria-selected]="selected()"
      [tabindex]="selected() ? 0 : -1"
      (click)="tabs.selected.set(value())"
    >
      <span class="tab__text"><ng-content /></span>
      @if (details(); as text) {
        <span class="tab__details">{{ text }}</span>
      }
    </button>
  `,
  styleUrl: './tab.scss',
  host: { role: 'presentation' },
})
export class Tab {
  protected readonly tabs = inject(Tabs);

  readonly value = input.required<string>();
  readonly details = input<string>();

  protected readonly id = computed(() => tabId(this.value()));
  protected readonly controls = computed(() => panelId(this.value()));
  protected readonly selected = computed(() => this.tabs.selected() === this.value());
}
