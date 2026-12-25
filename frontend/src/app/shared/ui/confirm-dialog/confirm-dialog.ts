import { Component, inject, input, linkedSignal, output, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { ChangeRequest } from '../../../core/http/change-request';
import { Tick } from '../../parcels/tick';
import { Dialog } from '../dialog/dialog';
import { ChangeFailureNotice } from '../notice/change-failure-notice';
import { SpecificErrors } from '../notice/error-notice';

/** Asks before a change, then sends it. The content explains what will happen. */
@Component({
  selector: 'app-confirm-dialog',
  imports: [ChangeFailureNotice, Dialog, Tick, TranslocoDirective],
  providers: [ChangeRequest],
  templateUrl: './confirm-dialog.html',
  styles: '.check__error { margin-inline-start: 32px; }',
})
export class ConfirmDialog<T> {
  protected readonly change = inject(ChangeRequest);

  readonly heading = input.required<string>();
  /** Text of the button that confirms. */
  readonly action = input.required<string>();
  readonly request = input.required<Observable<T>>();
  readonly closeLabel = input<string>();
  readonly danger = input(false);
  /** False while the page does not know yet what to explain. */
  readonly ready = input(true);
  /** Text of a box that must be ticked first. */
  readonly check = input<string>();
  readonly specificErrors = input<SpecificErrors>({});
  readonly done = output<T>();
  /** What the page shows is no longer true. */
  readonly outdated = output();
  readonly closed = output();

  protected readonly checked = signal(false);
  protected readonly checkMissing = linkedSignal({
    source: this.checked,
    computation: () => false,
  });

  protected confirm(): void {
    if (this.check() && !this.checked()) {
      this.checkMissing.set(true);
      return;
    }
    void this.change.send(this.request(), (result) => this.done.emit(result));
  }
}
