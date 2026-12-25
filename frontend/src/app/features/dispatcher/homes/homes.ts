import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { map } from 'rxjs';
import { deliversAtHome } from '../../../core/deliveries/home-drivers';
import { HomesApi } from '../../../core/deliveries/homes-api';
import { latestValue } from '../../../core/http/latest-value';
import { CityNames } from '../../../core/network/city-names';
import { StaffApi } from '../../../core/staff/staff-api';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { ownCityName } from '../own-city';
import { HomeTable } from './home-table/home-table';
import { HomesToGive } from './homes-to-give/homes-to-give';

/** The home deliveries of the city, and who has them. */
@Component({
  selector: 'app-homes',
  imports: [CountedPipe, HomesToGive, HomeTable, Tab, TabPanel, Tabs, TranslocoDirective, WorkPage],
  providers: [CityNames],
  templateUrl: './homes.html',
  styleUrl: '../panel.scss',
})
export class HomesPage {
  private readonly homesApi = inject(HomesApi);
  private readonly staffApi = inject(StaffApi);

  protected readonly city = ownCityName();
  protected readonly lists = rxResource({ stream: () => this.homesApi.homes() });
  protected readonly homes = latestValue(this.lists);
  protected readonly drivers = rxResource({
    stream: () =>
      this.staffApi.drivers(null).pipe(map((drivers) => drivers.filter(deliversAtHome))),
  });
  protected readonly selected = selectedTab(computed(() => ['toGive', 'given', 'out']));
}
