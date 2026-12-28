import {
  afterNextRender,
  booleanAttribute,
  Directive,
  ElementRef,
  inject,
  input,
} from '@angular/core';

/** For the title of a new step: the button that had the focus is gone, and screen readers read the title. */
@Directive({ selector: '[appFocusOnShow]', host: { tabindex: '-1' } })
export class FocusOnShow {
  readonly appFocusOnShow = input(true, { transform: booleanAttribute });

  constructor() {
    const { nativeElement } = inject<ElementRef<HTMLElement>>(ElementRef);
    afterNextRender(() => {
      if (this.appFocusOnShow()) {
        nativeElement.focus();
      }
    });
  }
}
