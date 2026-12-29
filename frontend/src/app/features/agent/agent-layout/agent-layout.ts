import { Component } from '@angular/core';
import {
  WorkspaceLayout,
  WorkspaceLink,
} from '../../../shared/ui/workspace-layout/workspace-layout';

const NEW_SHIPMENT_URL = '/agent/shipments/new';
const DESK_URL = '/agent/desk';
const COLLECTIONS_URL = '/agent/collections';
const CASH_URL = '/agent/cash';

@Component({
  selector: 'app-agent-layout',
  imports: [WorkspaceLayout],
  template: '<app-workspace-layout label="agent.menu.label" [links]="links" />',
})
export class AgentLayout {
  protected readonly links: WorkspaceLink[] = [
    {
      url: NEW_SHIPMENT_URL,
      icon: 'plus',
      label: 'agent.menu.newShipment',
      isCurrent: (url) => url.startsWith(NEW_SHIPMENT_URL),
    },
    {
      url: DESK_URL,
      icon: 'box',
      label: 'agent.menu.desk',
      isCurrent: (url) => url.startsWith(DESK_URL),
    },
    {
      url: COLLECTIONS_URL,
      icon: 'pickup',
      label: 'agent.menu.collections',
      isCurrent: (url) => url.startsWith(COLLECTIONS_URL),
    },
    {
      url: '/agent/shipments',
      icon: 'search',
      label: 'agent.menu.findShipment',
      // Also for the details of a shipment.
      isCurrent: (url) => url.startsWith('/agent/shipments') && !url.startsWith(NEW_SHIPMENT_URL),
    },
    {
      url: CASH_URL,
      icon: 'cash',
      label: 'agent.menu.cash',
      isCurrent: (url) => url.startsWith(CASH_URL),
    },
  ];
}
