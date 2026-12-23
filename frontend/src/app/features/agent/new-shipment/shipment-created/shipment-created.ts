import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { LocalDayPipe } from '../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../shared/ui/icon/icon';

@Component({
  selector: 'app-shipment-created',
  imports: [Icon, LocalDayPipe, RouterLink, TranslocoDirective],
  templateUrl: './shipment-created.html',
  styleUrl: './shipment-created.scss',
})
export class ShipmentCreated {
  readonly shipment = input.required<Shipment>();
  readonly createAnother = output();

  protected readonly language = inject(LanguageService).current;
  protected readonly copyResult = signal<'copied' | 'copyFailed' | null>(null);

  private readonly heading = viewChild.required<ElementRef<HTMLElement>>('heading');

  constructor() {
    // The form and its button are gone: without this, keyboard users would restart from the top.
    afterNextRender(() => this.heading().nativeElement.focus());
  }

  protected async copyNumber(): Promise<void> {
    try {
      await navigator.clipboard.writeText(this.shipment().trackingNumber);
      this.copyResult.set('copied');
    } catch {
      this.copyResult.set('copyFailed');
    }
  }
}
