import {
  afterRenderEffect,
  Component,
  DOCUMENT,
  ElementRef,
  inject,
  input,
  linkedSignal,
  model,
  Signal,
  WritableSignal,
} from '@angular/core';

export function tabId(value: string): string {
  return `tab-${value}`;
}

export function panelId(value: string): string {
  return `panel-${value}`;
}

/** The chosen tab. When it leaves the page, `first` takes its place. */
export function selectedTab(
  values: Signal<string[]>,
  first: (values: string[]) => string | undefined = ([value]) => value,
): WritableSignal<string> {
  return linkedSignal<string[], string>({
    source: values,
    computation: (current, previous) =>
      previous && current.includes(previous.value) ? previous.value : (first(current) ?? ''),
  });
}

/** Tabs that work with the arrow keys. Each `app-tab` shows the `appTabPanel` with the same value. */
@Component({
  selector: 'app-tabs',
  template: '<ng-content />',
  styleUrl: './tabs.scss',
  host: {
    role: 'tablist',
    '[attr.aria-label]': 'label()',
    '(keydown)': 'onKeydown($event)',
  },
})
export class Tabs {
  private readonly document = inject(DOCUMENT);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly label = input.required<string>();
  readonly selected = model.required<string>();

  constructor() {
    afterRenderEffect(() => {
      this.selected();
      this.showSelected();
    });
  }

  /** On a phone, the bar can be wider than the screen. */
  private showSelected(): void {
    const bar = this.host.nativeElement;
    const tab = bar.querySelector('[aria-selected=true]')?.getBoundingClientRect();
    if (!tab) {
      return;
    }
    const { left, right } = bar.getBoundingClientRect();
    bar.scrollLeft += Math.max(0, tab.right - right) + Math.min(0, tab.left - left);
  }

  protected onKeydown(event: KeyboardEvent): void {
    const tabs = [...this.host.nativeElement.querySelectorAll<HTMLElement>('[role=tab]')];
    const current = tabs.indexOf(event.target as HTMLElement);
    const next = this.document.documentElement.dir === 'rtl' ? -1 : 1;
    const targets: Record<string, number> = {
      ArrowRight: current + next,
      ArrowLeft: current - next,
      Home: 0,
      End: tabs.length - 1,
    };
    if (event.key in targets) {
      event.preventDefault();
      const target = tabs[(targets[event.key] + tabs.length) % tabs.length];
      target.focus();
      target.click();
    }
  }
}
