import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { forkJoin } from 'rxjs';
import { latestValue } from '../../../core/http/latest-value';
import { LanguageService } from '../../../core/i18n/language.service';
import { CityNames } from '../../../core/network/city-names';
import { DispatchApi } from '../../../core/transports/dispatch-api';
import { Arrival } from '../../../core/transports/transport.models';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { LocalDateTimePipe } from '../../../shared/format/locale-format.pipes';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { ownCityName } from '../own-city';
import { ArrivalCheck } from './arrival-check/arrival-check';

/** The transports whose parcels must be confirmed at the warehouse. */
@Component({
  selector: 'app-arrivals',
  imports: [
    ArrivalCheck,
    CountedPipe,
    LocalDateTimePipe,
    Tab,
    TabPanel,
    Tabs,
    TranslocoDirective,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './arrivals.html',
})
export class ArrivalsPage {
  private readonly dispatchApi = inject(DispatchApi);
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  protected readonly city = ownCityName();
  protected readonly lists = rxResource({
    stream: () =>
      forkJoin({ arrivals: this.dispatchApi.arrivals(), rounds: this.dispatchApi.rounds() }),
  });
  private readonly latest = latestValue(this.lists);
  protected readonly arrivals = computed(() => this.latest()?.arrivals);
  protected readonly selected = selectedTab(
    computed(() => this.arrivals()?.map(({ id }) => id) ?? []),
  );

  /** An arrival only has its departure. Undefined for a round of another day. */
  protected roundTime({ id }: Arrival): string | undefined {
    return this.latest()?.rounds.find((round) => round.id === id)?.time;
  }
}
