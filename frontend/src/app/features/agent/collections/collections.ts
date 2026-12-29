import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { SessionStore } from '../../../core/auth/session-store';
import { AgentCollectionApi } from '../../../core/collections/agent-collection-api';
import { Collection } from '../../../core/collections/collection.models';
import { latestValue } from '../../../core/http/latest-value';
import { CityNames } from '../../../core/network/city-names';
import { ConfirmDialog } from '../../../shared/ui/confirm-dialog/confirm-dialog';
import { Icon } from '../../../shared/ui/icon/icon';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { NoAgencyNotice } from '../own-agency/no-agency-notice';
import { ownAgency } from '../own-agency/own-agency';
import { COLLECTION_ERRORS } from './collection-errors';
import { CollectionTable } from './collection-table/collection-table';
import { PlanVisit } from './plan-visit/plan-visit';

const TABS = ['planned', 'toCallAgain', 'finishedToday'] as const;

/** The parcels that the senders asked the agency to collect at their home. */
@Component({
  selector: 'app-collections',
  imports: [
    CollectionTable,
    ConfirmDialog,
    Icon,
    NoAgencyNotice,
    PageHeader,
    PlanVisit,
    RouterLink,
    Tab,
    TabPanel,
    Tabs,
    TranslocoDirective,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './collections.html',
  styleUrl: './collections.scss',
})
export class CollectionsPage {
  private readonly api = inject(AgentCollectionApi);

  protected readonly agencyId = inject(SessionStore).agencyId;
  protected readonly agency = ownAgency();
  protected readonly errors = COLLECTION_ERRORS;
  protected readonly tabNames = TABS;
  protected readonly selected = selectedTab(computed(() => [...TABS]));

  protected readonly lists = rxResource({
    params: () => this.agencyId() ?? undefined,
    stream: () => this.api.collections(),
  });
  protected readonly collections = latestValue(this.lists);

  protected readonly canceling = signal<Collection | null>(null);
  protected readonly cancelRequest = computed(() => this.api.cancel(this.canceling()?.id ?? ''));
  protected readonly planning = signal<Collection | null>(null);

  protected finishCancel(page: WorkPage, { sender }: Collection): void {
    this.canceling.set(null);
    page.succeed({ key: 'agent.collections.cancel.done', params: { name: sender.name } });
  }
}
