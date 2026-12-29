import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { map } from 'rxjs';
import { DispatchCollectionApi } from '../../../core/collections/dispatch-collection-api';
import { deliversAtHome } from '../../../core/deliveries/home-drivers';
import { latestValue } from '../../../core/http/latest-value';
import { CityNames } from '../../../core/network/city-names';
import { StaffApi } from '../../../core/staff/staff-api';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { ownCityName } from '../own-city';
import { ToReceive } from './to-receive/to-receive';
import { VisitsToGive } from './visits-to-give/visits-to-give';

/** The home collections of the city: who goes there, and what the drivers bring back. */
@Component({
  selector: 'app-collections',
  imports: [
    CountedPipe,
    Tab,
    TabPanel,
    Tabs,
    ToReceive,
    TranslocoDirective,
    VisitsToGive,
    WorkPage,
  ],
  providers: [CityNames],
  template: `
    <app-work-page
      *transloco="let t; prefix: 'dispatcher.collections'"
      [heading]="t('title', { city: city() })"
      [lists]="lists"
      [loaded]="collections() !== undefined"
    >
      @if (collections(); as current) {
        <section class="card">
          <app-tabs #tabs [label]="t('tabs')" [(selected)]="selected">
            <app-tab value="toGive" [details]="current.toGive.length | counted: 'visits'">
              {{ t('toGive.tab') }}
            </app-tab>
            <app-tab value="withDriver" [details]="current.withDriver.length | counted: 'visits'">
              {{ t('withDriver.tab') }}
            </app-tab>
            <app-tab value="toReceive" [details]="parcelsToReceive() | counted: 'parcels'">
              {{ t('toReceive.tab') }}
            </app-tab>
          </app-tabs>
          <app-visits-to-give
            appTabPanel="toGive"
            inputId="driver-to-give"
            [tabs]="tabs"
            [visits]="current.toGive"
            [drivers]="drivers"
          />
          <app-visits-to-give
            appTabPanel="withDriver"
            inputId="driver-with-driver"
            withDriver
            [tabs]="tabs"
            [visits]="current.withDriver"
            [drivers]="drivers"
          />
          <app-to-receive appTabPanel="toReceive" [tabs]="tabs" [receipts]="current.toReceive" />
        </section>
      }
    </app-work-page>
  `,
})
export class CollectionsPage {
  private readonly collectionApi = inject(DispatchCollectionApi);
  private readonly staffApi = inject(StaffApi);

  protected readonly city = ownCityName();
  protected readonly lists = rxResource({ stream: () => this.collectionApi.collections() });
  protected readonly collections = latestValue(this.lists);
  /** The drivers who deliver at home also collect there. */
  protected readonly drivers = rxResource({
    stream: () =>
      this.staffApi.drivers(null).pipe(map((drivers) => drivers.filter(deliversAtHome))),
  });
  protected readonly selected = selectedTab(computed(() => ['toGive', 'withDriver', 'toReceive']));

  protected readonly parcelsToReceive = computed(() =>
    (this.collections()?.toReceive ?? []).reduce((total, { parcels }) => total + parcels.length, 0),
  );
}
