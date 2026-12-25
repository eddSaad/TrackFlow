import { booleanAttribute, Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { HomeParcel } from '../../../../core/deliveries/homes.models';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { Tick } from '../../../../shared/parcels/tick';
import { Badge } from '../../../../shared/ui/badge/badge';
import { ExpectedBadge } from './expected-badge';

/** Home deliveries, the late ones first. Only the parcels of the selection can be ticked. */
@Component({
  selector: 'app-home-table',
  imports: [Badge, CountedPipe, ExpectedBadge, LocalNumberPipe, Tick, TranslocoDirective],
  templateUrl: './home-table.html',
  styleUrls: ['../../../../shared/ui/table/table.scss', './home-table.scss'],
})
export class HomeTable {
  protected readonly language = inject(LanguageService).current;

  readonly parcels = input.required<readonly HomeParcel[]>();
  readonly selection = input<ParcelSelection>();
  readonly withDriver = input(false, { transform: booleanAttribute });
  readonly correct = output<HomeParcel>();

  protected readonly lateFirst = computed(() =>
    [...this.parcels()].sort((a, b) =>
      a.expectedDeliveryDate.localeCompare(b.expectedDeliveryDate),
    ),
  );
}
