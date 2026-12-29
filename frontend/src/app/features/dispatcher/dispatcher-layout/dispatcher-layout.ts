import { Component } from '@angular/core';
import {
  WorkspaceLayout,
  WorkspaceLink,
} from '../../../shared/ui/workspace-layout/workspace-layout';

@Component({
  selector: 'app-dispatcher-layout',
  imports: [WorkspaceLayout],
  template: '<app-workspace-layout label="dispatcher.menu.label" [links]="links" />',
})
export class DispatcherLayout {
  protected readonly links: WorkspaceLink[] = [
    {
      url: '/dispatcher/rounds',
      icon: 'pin',
      label: 'dispatcher.menu.rounds',
      isCurrent: (url) => url.startsWith('/dispatcher/rounds'),
    },
    {
      url: '/dispatcher/arrivals',
      icon: 'warehouse',
      label: 'dispatcher.menu.arrivals',
      isCurrent: (url) => url.startsWith('/dispatcher/arrivals'),
    },
    {
      url: '/dispatcher/trips',
      icon: 'truck',
      label: 'dispatcher.menu.trips',
      isCurrent: (url) => url.startsWith('/dispatcher/trips'),
    },
    {
      url: '/dispatcher/homes',
      icon: 'box',
      label: 'dispatcher.menu.homes',
      isCurrent: (url) => url.startsWith('/dispatcher/homes'),
    },
    {
      url: '/dispatcher/collections',
      icon: 'pickup',
      label: 'dispatcher.menu.collections',
      isCurrent: (url) => url.startsWith('/dispatcher/collections'),
    },
  ];
}
