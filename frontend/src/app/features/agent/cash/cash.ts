import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Params, Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { valueOf } from '../../../core/http/resource';
import { LanguageService } from '../../../core/i18n/language.service';
import { CityNames } from '../../../core/network/city-names';
import { CashApi } from '../../../core/payments/cash-api';
import { networkDay } from '../../../core/time/network-time';
import { LocalDayPipe } from '../../../shared/format/locale-format.pipes';
import { SpecificErrors } from '../../../shared/ui/notice/error-notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { NoAgencyNotice } from '../own-agency/no-agency-notice';
import { ownAgency } from '../own-agency/own-agency';
import { CashFilters } from './cash-filters/cash-filters';
import { toCashDay, toOnlyMine } from './cash-query';
import { CashSummary } from './cash-summary/cash-summary';
import { CashTable } from './cash-table/cash-table';

/** The cash received and given back at the agency of the agent, one day at a time. */
@Component({
  selector: 'app-cash',
  imports: [
    CashFilters,
    CashSummary,
    CashTable,
    LocalDayPipe,
    NoAgencyNotice,
    PageHeader,
    TranslocoDirective,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './cash.html',
  styleUrl: './cash.scss',
})
export class CashPage {
  private readonly cashApi = inject(CashApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  // Bound to the query parameters, so that Back and Reload keep the filters.
  readonly date = input(null, { transform: toCashDay });
  readonly onlyMine = input(false, { transform: toOnlyMine });

  protected readonly language = inject(LanguageService).current;
  protected readonly agencyId = inject(SessionStore).agencyId;
  protected readonly agency = ownAgency();
  protected readonly errors: SpecificErrors = { unavailable: 'agent.cash.unavailable' };

  protected readonly movements = rxResource({
    params: () => (this.agencyId() ? { date: this.date(), onlyMine: this.onlyMine() } : undefined),
    stream: ({ params }) => this.cashApi.day(params.date, params.onlyMine),
  });
  /** Empty while other filters load: the total of another day would be a wrong answer. */
  protected readonly cash = computed(() => valueOf(this.movements));
  protected readonly day = computed(() => this.date() ?? this.cash()?.date ?? networkDay());

  protected filterBy(queryParams: Params): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams,
      queryParamsHandling: 'merge',
    });
  }
}
