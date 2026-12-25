import { Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { ConfirmDialog } from '../../../shared/ui/confirm-dialog/confirm-dialog';
import { SpecificErrors } from '../../../shared/ui/notice/error-notice';

/** Asks before deactivating something. The content is for a warning. */
@Component({
  selector: 'app-deactivate-dialog',
  imports: [ConfirmDialog, TranslocoDirective],
  template: `
    <app-confirm-dialog
      *transloco="let t; prefix: 'admin.list'"
      [heading]="t('deactivateTitle', { name: name() })"
      [action]="t(warned() ? 'deactivateAnyway' : 'deactivate')"
      [request]="request()"
      [danger]="true"
      [ready]="ready()"
      [specificErrors]="specificErrors"
      (done)="deactivated.emit()"
      (closed)="closed.emit()"
    >
      <p class="text">{{ text() }}</p>
      <ng-content />
    </app-confirm-dialog>
  `,
  styles: '.text { margin: 0; }',
})
export class DeactivateDialog {
  readonly name = input.required<string>();
  readonly text = input.required<string>();
  readonly request = input.required<Observable<unknown>>();
  /** False while the page does not know yet if there is a warning. */
  readonly ready = input(true);
  readonly warned = input(false);
  readonly deactivated = output();
  readonly closed = output();

  protected readonly specificErrors: SpecificErrors = { notFound: 'admin.errors.notFound' };
}
