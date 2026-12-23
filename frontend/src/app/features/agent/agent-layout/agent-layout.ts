import { Component } from '@angular/core';
import {
  WorkspaceLayout,
  WorkspaceLink,
} from '../../../shared/ui/workspace-layout/workspace-layout';

const NEW_SHIPMENT_URL = '/agent/shipments/new';

@Component({
  selector: 'app-agent-layout',
  imports: [WorkspaceLayout],
  template: '<app-workspace-layout label="agent.menu.label" [links]="links" />',
})
export class AgentLayout {
  // The details page belongs to "Find a shipment", so that link is current on every other page.
  protected readonly links: WorkspaceLink[] = [
    {
      url: NEW_SHIPMENT_URL,
      icon: 'plus',
      label: 'agent.menu.newShipment',
      isCurrent: (url) => url.startsWith(NEW_SHIPMENT_URL),
    },
    {
      url: '/agent/shipments',
      icon: 'search',
      label: 'agent.menu.findShipment',
      isCurrent: (url) => !url.startsWith(NEW_SHIPMENT_URL),
    },
  ];
}
