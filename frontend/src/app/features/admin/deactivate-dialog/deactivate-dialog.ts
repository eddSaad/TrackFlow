import { Component, DestroyRef, inject, input, output, signal } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { ApiError, toApiError } from '../../../core/http/api-error';
import { untilDestroyed } from '../../../core/http/until-destroyed';
import { Dialog } from '../../../shared/ui/dialog/dialog';
import { ErrorNotice, SpecificErrors } from '../../../shared/ui/notice/error-notice';

/** Asks before deactivating something. The content is for a warning. */
@Component({
  selector: 'app-deactivate-dialog',
  imports: [Dialog, ErrorNotice, TranslocoDirective],
  template: `
    <app-dialog
      *transloco="let t; prefix: 'admin.list'"
      [heading]="t('deactivateTitle', { name: name() })"
      [busy]="saving()"
      (closed)="closed.emit()"
    >
      <p class="text">{{ text() }}</p>
      <ng-content />
      @if (error(); as apiError) {
        <app-error-notice dialogError [error]="apiError" [specific]="specificErrors" />
      }
      <button
        dialogAction
        class="button button--danger"
        type="button"
        [disabled]="saving() || !ready()"
        (click)="confirm()"
      >
        {{ t(warned() ? 'deactivateAnyway' : 'deactivate') }}
      </button>
    </app-dialog>
  `,
  styles: '.text { margin: 0; }',
})
export class DeactivateDialog {
  private readonly destroyRef = inject(DestroyRef);

  readonly name = input.required<string>();
  readonly text = input.required<string>();
  readonly request = input.required<Observable<unknown>>();
  /** False while the page does not know yet if there is a warning. */
  readonly ready = input(true);
  readonly warned = input(false);
  readonly deactivated = output();
  readonly closed = output();

  protected readonly specificErrors: SpecificErrors = { notFound: 'admin.errors.notFound' };
  protected readonly saving = signal(false);
  protected readonly error = signal<ApiError | null>(null);

  protected async confirm(): Promise<void> {
    if (this.saving()) {
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    try {
      if (await untilDestroyed(this.request(), this.destroyRef)) {
        this.deactivated.emit();
      }
    } catch (error) {
      this.error.set(toApiError(error));
    } finally {
      this.saving.set(false);
    }
  }
}
