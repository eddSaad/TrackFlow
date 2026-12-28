import { Routes } from '@angular/router';

export const customerRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./customer-layout/customer-layout').then((m) => m.CustomerLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'shipments' },
      {
        path: 'shipments',
        loadComponent: () => import('./shipments/shipments').then((m) => m.ShipmentsPage),
      },
      {
        path: 'shipments/:trackingNumber',
        loadComponent: () => import('./parcel/parcel').then((m) => m.ParcelPage),
      },
      { path: '**', redirectTo: 'shipments' },
    ],
  },
];
