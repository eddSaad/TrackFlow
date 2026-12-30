import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { apiErrorOf, valueOf } from '../../../core/http/resource';
import { LanguageService } from '../../../core/i18n/language.service';
import { CityNames } from '../../../core/network/city-names';
import { NetworkApi } from '../../../core/network/network-api';
import { StatisticsApi } from '../../../core/statistics/statistics-api';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { LocalDayPipe, LocalNumberPipe } from '../../../shared/format/locale-format.pipes';
import { ChoiceButtons } from '../../../shared/ui/choice-buttons/choice-buttons';
import { ErrorNotice, SpecificErrors } from '../../../shared/ui/notice/error-notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { cashByCity, toCityLines } from './city-lines';
import { CityTable } from './city-table/city-table';
import { DaysChart } from './days-chart/days-chart';
import { successPercent } from './delivery-numbers';
import { NumberTile } from './number-tile/number-tile';
import { DEFAULT_LENGTH, lastDays, toPeriodLength } from './period';

/** Parcels and cash of the last days, for all the cities. */
@Component({
  selector: 'app-statistics',
  imports: [
    ChoiceButtons,
    CityTable,
    CountedPipe,
    DaysChart,
    ErrorNotice,
    LocalDayPipe,
    LocalNumberPipe,
    NumberTile,
    PageHeader,
    TranslocoDirective,
  ],
  providers: [CityNames],
  templateUrl: './statistics.html',
  styleUrl: './statistics.scss',
})
export class StatisticsPage {
  private readonly statisticsApi = inject(StatisticsApi);
  private readonly networkApi = inject(NetworkApi);
  private readonly cityNames = inject(CityNames);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  protected readonly language = inject(LanguageService).current;

  /** Bound to the query parameter, so that Back and Reload keep the period. */
  readonly days = input(DEFAULT_LENGTH, { transform: toPeriodLength });
  protected readonly period = computed(() => lastDays(this.days()));

  protected readonly parcels = rxResource({
    params: () => this.period(),
    stream: ({ params }) => this.statisticsApi.parcels(params),
  });
  protected readonly cash = rxResource({
    params: () => this.period(),
    stream: ({ params }) => this.statisticsApi.cash(params),
  });
  protected readonly agencies = rxResource({ stream: () => this.networkApi.agencies() });

  // Empty while another period loads: its numbers must not be under the new dates.
  protected readonly parcelNumbers = computed(() => valueOf(this.parcels));
  protected readonly cashNumbers = computed(() => valueOf(this.cash));

  protected readonly parcelsError = computed(() => apiErrorOf(this.parcels));
  protected readonly cashError = computed(() => apiErrorOf(this.cash));
  protected readonly agenciesError = computed(() => apiErrorOf(this.agencies));
  protected readonly specificErrors: SpecificErrors = {
    unavailable: 'admin.statistics.parcelsUnavailable',
  };

  protected readonly success = computed(() => {
    const numbers = this.parcelNumbers();
    return numbers && successPercent(numbers.total);
  });
  protected readonly cityLines = computed(() => {
    const cash = this.cashNumbers();
    const agencies = valueOf(this.agencies);
    return toCityLines(
      this.parcelNumbers()?.cities,
      cash && agencies && cashByCity(cash.agencies, agencies),
      (a, b) => this.cityNames.of(a).localeCompare(this.cityNames.of(b), this.language()),
    );
  });

  protected show(days: number): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { days: days === DEFAULT_LENGTH ? null : days },
      queryParamsHandling: 'merge',
    });
  }
}
