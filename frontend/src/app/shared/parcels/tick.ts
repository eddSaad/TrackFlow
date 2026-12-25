import { booleanAttribute, Component, input, output } from '@angular/core';

/** A box to tick, large enough for a finger. Its content, if any, ticks it too. */
@Component({
  selector: 'app-tick',
  template: `
    <label class="tick">
      <input
        class="tick__box"
        type="checkbox"
        [checked]="ticked()"
        [indeterminate]="partly()"
        [attr.aria-label]="textHidden() ? label() : null"
        (change)="tickedChange.emit($any($event.target).checked)"
      />
      @if (!textHidden()) {
        <span>{{ label() }}</span>
      }
      <ng-content />
    </label>
  `,
  styles: `
    .tick {
      display: inline-flex;
      align-items: center;
      gap: 10px;
      min-inline-size: 44px;
      min-block-size: 44px;
      font-weight: 500;
      cursor: pointer;
    }

    .tick__box {
      flex: none;
      inline-size: 22px;
      block-size: 22px;
      margin: 0;
      accent-color: var(--color-navy);
      cursor: pointer;
    }
  `,
})
export class Tick {
  readonly label = input.required<string>();
  readonly ticked = input.required<boolean>();
  /** For a box that stands for several ones. */
  readonly partly = input(false);
  /** Only for screen readers, when the row of a table already shows it. */
  readonly textHidden = input(false, { transform: booleanAttribute });
  readonly tickedChange = output<boolean>();
}
