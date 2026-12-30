import { Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Badge } from '../../../../shared/ui/badge/badge';
import { Icon } from '../../../../shared/ui/icon/icon';
import { CityLine } from '../city-lines';
import { isLowSuccess, readableTime, successPercent } from '../delivery-numbers';

/** Parcels and cash of each city. The content is shown under the title. */
@Component({
  selector: 'app-city-table',
  imports: [Badge, CountedPipe, Icon, LocalNumberPipe, TranslocoDirective],
  templateUrl: './city-table.html',
  styleUrls: ['../../../../shared/ui/table/table-look.scss', './city-table.scss'],
})
export class CityTable {
  protected readonly cityNames = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly lines = input.required<readonly CityLine[]>();
  readonly loading = input.required<boolean>();
  readonly cashFailed = input.required<boolean>();

  protected readonly successPercent = successPercent;
  protected readonly isLow = isLowSuccess;
  protected readonly readableTime = readableTime;
}
