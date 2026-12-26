import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { latestValue } from '../../../core/http/latest-value';
import { CityNames } from '../../../core/network/city-names';
import { DeskApi } from '../../../core/transports/desk-api';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { NoAgencyNotice } from '../own-agency/no-agency-notice';
import { ownAgency } from '../own-agency/own-agency';
import { DeskTable } from './desk-table/desk-table';
import { ReceiveParcels } from './receive-parcels/receive-parcels';
import { SendParcels } from './send-parcels/send-parcels';

const TABS = ['toSend', 'arriving', 'ready', 'giveBack'] as const;

/** The parcels that wait for something at the agency of the agent. */
@Component({
  selector: 'app-desk',
  imports: [
    DeskTable,
    NoAgencyNotice,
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

  protected readonly agencyId = inject(SessionStore).agencyId;
  protected readonly agency = ownAgency();
  protected readonly tabNames = TABS;
  protected readonly selected = selectedTab(computed(() => [...TABS]));

  protected readonly lists = rxResource({
    params: () => this.agencyId() ?? undefined,
    stream: () => this.deskApi.get(),
  });
  protected readonly desk = latestValue(this.lists);
}
