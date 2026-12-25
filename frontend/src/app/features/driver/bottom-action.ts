import { Component } from '@angular/core';

/** The main action of a page, always at the bottom of the screen, near the thumb. */
@Component({
  selector: 'app-bottom-action',
  template: '<ng-content />',
  styles: `
    /* The margins cancel the padding of the page. */
    :host {
      position: sticky;
      inset-block-end: var(--driver-links-size, 0px);
      z-index: 1;
      display: flex;
      flex-direction: column;
      gap: 12px;
      margin: auto -36px -48px;
      padding: 12px 36px;
      border-block-start: 1px solid var(--color-line);
      background: var(--color-surface);
    }

    @media (width < 600px) {
      :host {
        margin: auto -16px -40px;
        padding-inline: 16px;
      }
    }
  `,
})
export class BottomAction {}
