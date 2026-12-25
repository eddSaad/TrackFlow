import { afterNextRender, Component, computed, inject, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverApi } from '../../../core/deliveries/driver-api';
import { latestValue } from '../../../core/http/latest-value';
import { CountedPipe } from '../../../shared/format/counted.pipe';
import { Tab } from '../../../shared/ui/tabs/tab';
import { TabPanel } from '../../../shared/ui/tabs/tab-panel';
import { selectedTab, Tabs } from '../../../shared/ui/tabs/tabs';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { LOAD_ERRORS } from '../driver-errors';
import { LastDelivery } from '../last-delivery';
import { ToBringBack } from './to-bring-back';
import { ToDeliver } from './to-deliver';
import { ToTake } from './to-take';

/** The home deliveries of the driver. */
@Component({
  selector: 'app-deliveries',
  imports: [
    CountedPipe,
    Tab,
    TabPanel,
    Tabs,
    ToBringBack,
    ToDeliver,
    ToTake,
    TranslocoDirective,
    WorkPage,
  ],
  template: `
    <app-work-page
      *transloco="let t; prefix: 'driver.deliveries'"
      [heading]="t('title')"
      [lists]="lists"
      [loaded]="deliveries() !== undefined"
      [specificErrors]="loadErrors"
    >
      @if (deliveries(); as current) {
        <app-tabs #tabs [label]="t('tabs')" [(selected)]="selected">
          <app-tab value="toTake" [details]="current.toTake.length | counted: 'parcels'">
            {{ t('toTake.tab') }}
          </app-tab>
          <app-tab value="toDeliver" [details]="current.toDeliver.length | counted: 'parcels'">
            {{ t('toDeliver.tab') }}
          </app-tab>
          <app-tab value="toBringBack" [details]="current.toBringBack.length | counted: 'parcels'">
            {{ t('toBringBack.tab') }}
          </app-tab>
        </app-tabs>
        <app-to-take appTabPanel="toTake" [tabs]="tabs" [parcels]="current.toTake" />
        <app-to-deliver appTabPanel="toDeliver" [tabs]="tabs" [parcels]="current.toDeliver" />
        <app-to-bring-back
          appTabPanel="toBringBack"
          [tabs]="tabs"
          [parcels]="current.toBringBack"
        />
      }
    </app-work-page>
  `,
  styles: `
    :host {
      display: contents;
    }

    /* The three tabs need the whole width of a phone. */
    @media (width < 600px) {
      app-tabs {
        margin-inline: -16px;
      }
    }
  `,
})
export class DeliveriesPage {
  private readonly driverApi = inject(DriverApi);
  private readonly page = viewChild.required(WorkPage);

  protected readonly loadErrors = LOAD_ERRORS;
  protected readonly lists = rxResource({ stream: () => this.driverApi.deliveries() });
  protected readonly deliveries = latestValue(this.lists);

  protected readonly selected = selectedTab(
    computed(() => (this.deliveries() ? ['toTake', 'toDeliver', 'toBringBack'] : [])),
    () => this.mostUseful(),
  );

  constructor() {
    const message = inject(LastDelivery).take();
    if (message) {
      afterNextRender(() => this.page().succeed(message));
    }
  }

  /** A driver on the road opens this page to deliver. */
  private mostUseful(): string {
    const { toTake = [], toDeliver = [], toBringBack = [] } = this.deliveries() ?? {};
    if (toDeliver.length > 0) {
      return 'toDeliver';
    }
    return toTake.length === 0 && toBringBack.length > 0 ? 'toBringBack' : 'toTake';
  }
}
