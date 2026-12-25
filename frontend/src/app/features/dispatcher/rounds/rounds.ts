import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { latestValue } from '../../../core/http/latest-value';
import { CityNames } from '../../../core/network/city-names';
import { StaffApi } from '../../../core/staff/staff-api';
import { isSunday } from '../../../core/time/network-time';
import { DispatchApi } from '../../../core/transports/dispatch-api';
import { Round } from '../../../core/transports/transport.models';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { Notice } from '../../../shared/ui/notice/notice';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { ownCityName } from '../own-city';
import { ExtraRound } from './extra-round/extra-round';
import { RoundPanel } from './round-panel/round-panel';
import { RoundTable } from './round-table/round-table';
import { totalsOf } from './round-totals';

/** The rounds of today between the warehouse and the agencies of the city. */
@Component({
  selector: 'app-rounds',
  imports: [
    CountedPipe,
    ExtraRound,
    Notice,
    RoundPanel,
    RoundTable,
    Tab,
    TabPanel,
    Tabs,
    TranslocoDirective,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './rounds.html',
  styleUrl: '../panel.scss',
})
export class RoundsPage {
  private readonly dispatchApi = inject(DispatchApi);
  private readonly staffApi = inject(StaffApi);

  protected readonly city = ownCityName();
  protected readonly lists = rxResource({ stream: () => this.dispatchApi.rounds() });
  protected readonly rounds = latestValue(this.lists);
  protected readonly vans = rxResource({ stream: () => this.staffApi.drivers('VAN') });

  /** The only planned round that has the parcels waiting now. */
  protected readonly next = computed(() =>
    this.rounds()?.find(({ state }) => state === 'TO_PREPARE'),
  );
  protected readonly noPlannedRound = computed(() => !this.next() && isSunday());

  // There is one round at each time.
  protected readonly selected = selectedTab(
    computed(() => this.rounds()?.map(({ time }) => time) ?? []),
    (times) => this.next()?.time ?? times.at(-1),
  );
  protected readonly addingRound = signal(false);

  protected parcelsOf(round: Round): number {
    const { toBring, toPickUp } = totalsOf(round);
    return toBring + toPickUp;
  }

  protected isLater(round: Round): boolean {
    return round.state === 'TO_PREPARE' && round !== this.next();
  }
}
