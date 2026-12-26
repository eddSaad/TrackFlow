import { booleanAttribute, Component, ElementRef, input, output, viewChild } from '@angular/core';

/** A box to tick, large enough for a finger. Its content, if any, ticks it too. */
@Component({
  selector: 'app-tick',
  template: `
    <label class="tick">
      <input
        #box
        class="tick__box"
        type="checkbox"
        [checked]="ticked()"
        [indeterminate]="partly()"
        [attr.aria-label]="textHidden() ? label() : null"
        [attr.aria-invalid]="errorId() ? true : null"
        [attr.aria-describedby]="errorId()"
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
  private readonly box = viewChild.required<ElementRef<HTMLInputElement>>('box');

  readonly label = input.required<string>();
  readonly ticked = input.required<boolean>();
  /** For a box that stands for several ones. */
  readonly partly = input(false);
  /** Only for screen readers, when the row of a table already shows it. */
  readonly textHidden = input(false, { transform: booleanAttribute });
  /** Id of the message that says why the box must be ticked, while the page shows it. */
  readonly errorId = input<string>();
  readonly tickedChange = output<boolean>();

  focus(): void {
    this.box().nativeElement.focus();
  }
}
