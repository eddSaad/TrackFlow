import { Component } from '@angular/core';
import {
  WorkspaceLayout,
  WorkspaceLink,
} from '../../../shared/ui/workspace-layout/workspace-layout';

@Component({
  selector: 'app-admin-layout',
  imports: [WorkspaceLayout],
  template: '<app-workspace-layout label="admin.menu.label" [links]="links" />',
})
export class AdminLayout {
  protected readonly links: WorkspaceLink[] = [
    {
      url: '/admin/agencies',
      icon: 'pin',
      label: 'admin.menu.agencies',
      isCurrent: (url) => url.startsWith('/admin/agencies'),
    },
    {
      url: '/admin/staff',
      icon: 'user',
      label: 'admin.menu.staff',
      isCurrent: (url) => url.startsWith('/admin/staff'),
    },
  ];
}
