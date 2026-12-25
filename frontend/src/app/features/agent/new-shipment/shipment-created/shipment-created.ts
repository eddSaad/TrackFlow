import {
  afterNextRender,
  Component,
  computed,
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
import { City } from '../../../../core/network/network.models';
import { CreationResult } from '../../../../core/shipments/shipment.models';
import { CityNamePipe } from '../../../../shared/format/city-name.pipe';
import { LocalDayPipe, LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Icon } from '../../../../shared/ui/icon/icon';
import { Notice } from '../../../../shared/ui/notice/notice';

@Component({
  selector: 'app-shipment-created',
  imports: [
    CityNamePipe,
    Icon,
    LocalDayPipe,
    LocalNumberPipe,
    Notice,
    RouterLink,
    TranslocoDirective,
  ],
  templateUrl: './shipment-created.html',
  styleUrls: ['../../../../shared/ui/lines.scss', './shipment-created.scss'],
})
export class ShipmentCreated {
  readonly result = input.required<CreationResult>();
  readonly cities = input.required<readonly City[]>();
  readonly createAnother = output();

  protected readonly shipment = computed(() => this.result().shipment);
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
