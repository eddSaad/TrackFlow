import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { ShipmentSearch } from '../../../shared/ui/shipment-search/shipment-search';

@Component({
  selector: 'app-find-shipment',
  imports: [PageHeader, ShipmentSearch, TranslocoDirective],
  template: `
    <ng-container *transloco="let t; prefix: 'agent.search'">
      <app-page-header [heading]="t('title')" />
      <main class="page">
        <p class="help">{{ t('help') }}</p>
        <app-shipment-search pageUrl="/agent/shipments" />
      </main>
    </ng-container>
  `,
  styles: `
    .help {
      margin-block: 0 16px;
      color: var(--color-muted);
    }
  `,
})
export class FindShipment {}
