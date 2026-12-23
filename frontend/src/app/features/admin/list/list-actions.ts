import { DestroyRef, inject, Injectable, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiError, toApiError } from '../../../core/http/api-error';
import { untilDestroyed } from '../../../core/http/until-destroyed';
import { Message } from '../../../shared/ui/success-message/success-message';

/** Changes made from a list, one at a time, and what the page says about the last one. */
@Injectable()
export class ListActions {
  private readonly destroyRef = inject(DestroyRef);

  readonly busy = signal(false);
  readonly success = signal<Message | null>(null);
  readonly error = signal<ApiError | null>(null);

  succeed(key: string, params: Record<string, string>): void {
    this.error.set(null);
    this.success.set({ key, params });
  }

  clear(): void {
    this.error.set(null);
    this.success.set(null);
  }

  /** Runs a change without a dialog, then `reload` when the list on the page is out of date. */
  async run(request: Observable<unknown>, message: Message, reload: () => void): Promise<void> {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.clear();
    try {
      await untilDestroyed(request, this.destroyRef);
      this.succeed(message.key, message.params);
      reload();
    } catch (error) {
      const apiError = toApiError(error);
      this.error.set(apiError);
      if (apiError === 'conflict' || apiError === 'notFound') {
        reload();
      }
    } finally {
      this.busy.set(false);
    }
  }
}
