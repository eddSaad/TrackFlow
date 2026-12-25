import { afterNextRender, ElementRef, Injector } from '@angular/core';

/** Moves the keyboard focus once the page shows the result of an action: the button it was on can be gone. */
export function focusLater(
  target: () => ElementRef<HTMLElement> | undefined,
  injector: Injector,
): void {
  afterNextRender(() => target()?.nativeElement.focus(), { injector });
}
