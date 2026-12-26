import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import {
  ArrivingParcel,
  DeskParcel,
  ReadyParcel,
  ReturnedParcel,
} from '../../../../core/transports/desk.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { MissingBadge } from '../../../../shared/parcels/missing-badge';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { ReasonBadge } from '../../../../shared/parcels/reason-badge';
import { Tick } from '../../../../shared/parcels/tick';
import { TickAll } from '../../../../shared/parcels/tick-all';
import { Badge } from '../../../../shared/ui/badge/badge';
import { DaysLeft } from './days-left';
import { SettlementBadge } from './settlement-badge';

/** The person is the same field, but each list calls it by its role. */
export type DeskColumn =
  | 'sender'
  | 'recipient'
  | 'customer'
  | 'goingTo'
  | 'weight'
  | 'mode'
  | 'reason'
  | 'collectionReason'
  | 'state'
  | 'daysLeft'
  | 'calls'
  | 'money';

type DeskRow = DeskParcel & Partial<ArrivingParcel & ReadyParcel & ReturnedParcel>;

/** Table of one list of the desk. With a selection, its parcels can be ticked. */
@Component({
  selector: 'app-desk-table',
  imports: [
    Badge,
    CountedPipe,
    DaysLeft,
    LocalNumberPipe,
    MissingBadge,
    ReasonBadge,
    RouterLink,
    SettlementBadge,
    Tick,
    TickAll,
    TranslocoDirective,
  ],
  templateUrl: './desk-table.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', './desk-table.scss'],
})
export class DeskTable {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly parcels = input.required<readonly DeskRow[]>();
  readonly columns = input.required<readonly DeskColumn[]>();
  readonly selection = input<ParcelSelection>();
}
