import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { latestValue } from '../../../core/http/latest-value';
import { CityNames } from '../../../core/network/city-names';
import { StaffApi } from '../../../core/staff/staff-api';
import { DispatchApi } from '../../../core/transports/dispatch-api';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { ownCityName } from '../own-city';
import { StartedTrip } from './started-trip';
import { TripPreparation } from './trip-preparation/trip-preparation';

/** The parcels that leave for another city, and the trips started today. */
@Component({
  selector: 'app-trips',
  imports: [
    CountedPipe,
    StartedTrip,
    Tab,
    TabPanel,
    Tabs,
    TranslocoDirective,
    TripPreparation,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './trips.html',
})
export class TripsPage {
  private readonly dispatchApi = inject(DispatchApi);
  private readonly staffApi = inject(StaffApi);
  protected readonly cities = inject(CityNames);

  protected readonly city = ownCityName();
  protected readonly lists = rxResource({ stream: () => this.dispatchApi.trips() });
  protected readonly trips = latestValue(this.lists);
  protected readonly drivers = rxResource({ stream: () => this.staffApi.drivers('INTERCITY') });
  protected readonly selected = selectedTab(
    computed(() => {
      const { destinations, trips } = this.trips() ?? { destinations: [], trips: [] };
      return [...destinations.map(({ cityCode }) => cityCode), ...trips.map(({ id }) => id)];
    }),
  );
}
