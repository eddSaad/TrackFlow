import {
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { valueOf } from '../../../../core/http/resource';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Call } from '../../../../core/shipments/call.models';
import { ShipmentApi } from '../../../../core/shipments/shipment-api';
import { focusLater } from '../../../../shared/focus-later';
import { LocalDateTimePipe } from '../../../../shared/format/locale-format.pipes';
import { Notice } from '../../../../shared/ui/notice/notice';
import { Message, SuccessMessage } from '../../../../shared/ui/success-message/success-message';
import { CallForm } from './call-form';

/** Calls of the agents to the recipient. */
@Component({
  selector: 'app-calls-card',
  imports: [CallForm, LocalDateTimePipe, Notice, SuccessMessage, TranslocoDirective],
  templateUrl: './calls-card.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', '../table-card.scss'],
})
export class CallsCard {
  private readonly shipmentApi = inject(ShipmentApi);
  private readonly injector = inject(Injector);
  private readonly heading = viewChild<ElementRef<HTMLElement>>('heading');
  protected readonly language = inject(LanguageService).current;

  readonly trackingNumber = input.required<string>();
  readonly canAdd = input.required<boolean>();
  /** The shipment on the page is no longer the current one. */
  readonly outdated = output();

  protected readonly calls = rxResource({
    params: () => this.trackingNumber(),
    stream: ({ params }) => this.shipmentApi.calls(params),
  });
  protected readonly newestFirst = computed(() => {
    const calls = valueOf(this.calls);
    return calls && [...calls].reverse();
  });
  protected readonly success = signal<Message | null>(null);

  protected show(call: Call): void {
    this.calls.update((calls) => [...(calls ?? []), call]);
    this.success.set({ key: 'agent.calls.done', params: {} });
    focusLater(() => this.heading(), this.injector);
  }
}
