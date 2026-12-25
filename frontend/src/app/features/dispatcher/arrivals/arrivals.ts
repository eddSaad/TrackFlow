import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { forkJoin } from 'rxjs';
import { HomesApi } from '../../../core/deliveries/homes-api';
import { HomeReturns } from '../../../core/deliveries/homes.models';
import { latestValue } from '../../../core/http/latest-value';
import { LanguageService } from '../../../core/i18n/language.service';
import { CityNames } from '../../../core/network/city-names';
import { DispatchApi } from '../../../core/transports/dispatch-api';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { RoundTimePipe } from '../../../shared/format/locale-format.pipes';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { ownCityName } from '../own-city';
import { ArrivalCheck } from './arrival-check/arrival-check';
import { ReturnCheck } from './return-check/return-check';

/** What must be confirmed at the warehouse: the parcels of the transports, and the failed home deliveries. */
@Component({
  selector: 'app-arrivals',
  imports: [
    ArrivalCheck,
    CountedPipe,
    ReturnCheck,
    RoundTimePipe,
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
  private readonly homesApi = inject(HomesApi);
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  protected readonly city = ownCityName();
  protected readonly lists = rxResource({
    stream: () =>
      forkJoin({ arrivals: this.dispatchApi.arrivals(), returns: this.homesApi.returns() }),
  });
  protected readonly work = latestValue(this.lists);
  protected readonly selected = selectedTab(
    computed(() => {
      const { arrivals = [], returns = [] } = this.work() ?? {};
      return [...arrivals.map(({ id }) => id), ...returns.map(this.returnsTab)];
    }),
  );

  protected returnsTab({ driver }: HomeReturns): string {
    return `returns-${driver.id}`;
  }
}
