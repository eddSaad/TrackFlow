import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import { Arrival, ArrivingParcel } from '../../../../core/transports/transport.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { MissingBadge } from '../../../../shared/parcels/missing-badge';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { Tick } from '../../../../shared/parcels/tick';
import { PutWith } from '../put-with';

@Component({
  selector: 'app-arrival-table',
  imports: [LocalNumberPipe, MissingBadge, PutWith, Tick, TranslocoDirective],
  templateUrl: './arrival-table.html',
  styleUrl: '../../../../shared/ui/table/table.scss',
})
export class ArrivalTable {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly arrival = input.required<Arrival>();
  readonly parcels = input.required<readonly ArrivingParcel[]>();
  readonly selection = input.required<ParcelSelection>();
  /** Name of the column with the agency, or the city of a trip. */
  readonly placeLabel = input.required<string>();
}
