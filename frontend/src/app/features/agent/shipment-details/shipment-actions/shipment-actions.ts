import { Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { City } from '../../../../core/network/network.models';
import { Shipment } from '../../../../core/shipments/shipment.models';
import { CityNamePipe } from '../../../../shared/format/city-name.pipe';
import { LocalDateTimePipe, LocalDayPipe } from '../../../../shared/format/locale-format.pipes';
import { ConfirmedAction, confirmedActions, SHIPMENT_ACTIONS } from '../shipment-action';
import { nextStepOf } from './next-step';

/** What happens next to the parcel, and what the agent can do with it. */
@Component({
  selector: 'app-shipment-actions',
  imports: [CityNamePipe, LocalDateTimePipe, LocalDayPipe, TranslocoDirective],
  templateUrl: './shipment-actions.html',
  styleUrl: './shipment-actions.scss',
})
export class ShipmentActions {
  protected readonly language = inject(LanguageService).current;

  readonly shipment = input.required<Shipment>();
  readonly cities = input.required<readonly City[]>();
  readonly requested = output<ConfirmedAction>();

  protected readonly settings = SHIPMENT_ACTIONS;
  protected readonly actions = computed(() => confirmedActions(this.shipment()));
  protected readonly nextStep = computed(() => nextStepOf(this.shipment()));
}
