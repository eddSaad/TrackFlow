import {
  afterNextRender,
  Component,
  DestroyRef,
  DOCUMENT,
  ElementRef,
  inject,
  input,
  output,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

/**
 * Modal dialog, open for as long as it is in the page.
 * The content marked with `dialogAction` goes next to the button that closes it, `dialogError` above them.
 */
@Component({
  selector: 'app-dialog',
  imports: [TranslocoDirective],
  templateUrl: './dialog.html',
  styleUrl: './dialog.scss',
})
export class Dialog {
  private readonly document = inject(DOCUMENT);
  private readonly element = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  readonly heading = input.required<string>();
  /** While a request runs, the dialog cannot be closed: its result would be lost. */
  readonly busy = input(false);
  /** Text of the button that closes the dialog, when "Cancel" is not clear enough. */
  readonly closeLabel = input<string>();
  readonly closed = output();

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const opener = this.document.activeElement as HTMLElement | null;
      this.element().nativeElement.showModal();
      // The browser only does it when the dialog is closed before it leaves the page.
      destroyRef.onDestroy(() => opener?.focus());
    });
  }

  protected onCancel(event: Event): void {
    if (this.busy()) {
      event.preventDefault();
    }
  }

  protected onClose(): void {
    // Some browsers do not let a page refuse a second Escape.
    if (this.busy()) {
      this.element().nativeElement.showModal();
    } else {
      this.closed.emit();
    }
  }
}
