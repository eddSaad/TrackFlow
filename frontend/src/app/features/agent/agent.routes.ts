import { Routes } from '@angular/router';

export const agentRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./agent-layout/agent-layout').then((m) => m.AgentLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'shipments/new' },
      {
        path: 'shipments/new',
        loadComponent: () => import('./new-shipment/new-shipment').then((m) => m.NewShipmentPage),
      },
      {
        path: 'desk',
        loadComponent: () => import('./desk/desk').then((m) => m.DeskPage),
      },
      {
        path: 'collections',
        loadComponent: () => import('./collections/collections').then((m) => m.CollectionsPage),
      },
      {
        path: 'collections/new',
        loadComponent: () =>
          import('./new-collection/new-collection').then((m) => m.NewCollectionPage),
      },
      {
        path: 'cash',
        loadComponent: () => import('./cash/cash').then((m) => m.CashPage),
      },
      {
        path: 'shipments',
        loadComponent: () => import('./find-shipment/find-shipment').then((m) => m.FindShipment),
      },
      {
        path: 'shipments/:trackingNumber',
        loadComponent: () =>
          import('./shipment-details/shipment-details').then((m) => m.ShipmentDetails),
      },
    ],
  },
];
