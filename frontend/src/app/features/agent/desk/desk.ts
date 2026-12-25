import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { latestValue } from '../../../core/http/latest-value';
import { valueOf } from '../../../core/http/resource';
import { CityNames } from '../../../core/network/city-names';
import { NetworkApi } from '../../../core/network/network-api';
import { DeskApi } from '../../../core/transports/desk-api';
import { Notice } from '../../../shared/ui/notice/notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { DeskTable } from './desk-table/desk-table';
import { ReceiveParcels } from './receive-parcels/receive-parcels';
import { SendParcels } from './send-parcels/send-parcels';

const TABS = ['toSend', 'arriving', 'ready', 'giveBack'] as const;

/** The parcels that wait for something at the agency of the agent. */
@Component({
  selector: 'app-desk',
  imports: [
    DeskTable,
    Notice,
    PageHeader,
    ReceiveParcels,
    SendParcels,
    Tab,
    TabPanel,
    Tabs,
    TranslocoDirective,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './desk.html',
  styleUrl: './desk.scss',
})
export class DeskPage {
  private readonly deskApi = inject(DeskApi);
  private readonly networkApi = inject(NetworkApi);
  private readonly cities = inject(CityNames);

  protected readonly agencyId = inject(SessionStore).agencyId;
  protected readonly tabNames = TABS;
  protected readonly selected = selectedTab(computed(() => [...TABS]));

  protected readonly lists = rxResource({
    params: () => this.agencyId() ?? undefined,
    stream: () => this.deskApi.get(),
  });
  protected readonly desk = latestValue(this.lists);

  private readonly agencyDetails = rxResource({
    params: () => this.agencyId() ?? undefined,
    stream: ({ params }) => this.networkApi.agency(params),
  });
  /** Undefined until its name is known: the page works without it. */
  protected readonly agency = computed(() => {
    const agency = valueOf(this.agencyDetails);
    return agency && { name: agency.name, city: this.cities.of(agency.cityCode) };
  });
}
