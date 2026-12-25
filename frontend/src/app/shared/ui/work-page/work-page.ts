import {
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  input,
  ResourceRef,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf } from '../../../core/http/resource';
import { focusLater } from '../../focus-later';
import { Icon } from '../icon/icon';
import { ErrorNotice, SpecificErrors } from '../notice/error-notice';
import { PageHeader } from '../page-header/page-header';
import { Message, SuccessMessage } from '../success-message/success-message';

/**
 * Page of lists that other people change too: it can load them again, and says what the last action did.
 * The components of its content inject it.
 */
@Component({
  selector: 'app-work-page',
  imports: [ErrorNotice, Icon, PageHeader, SuccessMessage, TranslocoDirective],
  templateUrl: './work-page.html',
  styleUrl: './work-page.scss',
})
export class WorkPage {
  private readonly injector = inject(Injector);
  private readonly result = viewChild<ElementRef<HTMLElement>>('result');

  readonly heading = input.required<string>();
  readonly lists = input.required<ResourceRef<unknown>>();
  /** True as soon as there are lists to show, even old ones. */
  readonly loaded = input.required<boolean>();
  readonly specificErrors = input<SpecificErrors>({});

  protected readonly success = signal<Message | null>(null);
  protected readonly error = computed(() => apiErrorOf(this.lists()));

  /** To call before a new action: its result replaces this message. */
  clearMessage(): void {
    this.success.set(null);
  }

  reload(): void {
    this.clearMessage();
    this.lists().reload();
  }

  succeed(message: Message): void {
    this.lists().reload();
    this.success.set(message);
    focusLater(() => this.result(), this.injector);
  }
}
