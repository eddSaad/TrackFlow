import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import { TripParcel } from '../../../../core/transports/parcel.models';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { ReasonBadge } from '../../../../shared/parcels/reason-badge';
import { Tick } from '../../../../shared/parcels/tick';

/** Parcels of a trip. With a selection, they can be ticked. */
@Component({
  selector: 'app-trip-table',
  imports: [LocalNumberPipe, ReasonBadge, Tick, TranslocoDirective],
  templateUrl: './trip-table.html',
  styleUrl: '../../../../shared/ui/table/table.scss',
})
export class TripTable {
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly parcels = input.required<readonly TripParcel[]>();
  readonly selection = input<ParcelSelection>();
}
