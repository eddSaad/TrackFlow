import { computed, Directive, input } from '@angular/core';
import { panelId, tabId, Tabs } from './tabs';

/** Content of a tab. It stays in the page while it is hidden, so that nothing typed or ticked is lost. */
@Directive({
  selector: '[appTabPanel]',
  host: {
    role: 'tabpanel',
    '[id]': 'id()',
    '[attr.aria-labelledby]': 'labelledBy()',
    '[hidden]': 'tabs().selected() !== value()',
  },
})
export class TabPanel {
  readonly value = input.required<string>({ alias: 'appTabPanel' });
  readonly tabs = input.required<Tabs>();

  protected readonly id = computed(() => panelId(this.value()));
  protected readonly labelledBy = computed(() => tabId(this.value()));
}
