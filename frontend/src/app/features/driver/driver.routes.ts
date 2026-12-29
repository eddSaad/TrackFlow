import { Routes } from '@angular/router';
import { driverTypeGuard, redirectToDriverHome } from './driver-home';

export const driverRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./driver-layout/driver-layout').then((m) => m.DriverLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: redirectToDriverHome },
      {
        path: 'deliveries',
        canActivate: [driverTypeGuard('MOTORBIKE', 'VAN')],
        loadComponent: () => import('./deliveries/deliveries').then((m) => m.DeliveriesPage),
      },
      {
        path: 'deliveries/:trackingNumber',
        canActivate: [driverTypeGuard('MOTORBIKE', 'VAN')],
        loadComponent: () => import('./parcel/parcel').then((m) => m.ParcelPage),
      },
      {
        path: 'collections',
        canActivate: [driverTypeGuard('MOTORBIKE', 'VAN')],
        loadComponent: () => import('./collections/collections').then((m) => m.CollectionsPage),
      },
      {
        path: 'collections/:id',
        canActivate: [driverTypeGuard('MOTORBIKE', 'VAN')],
        loadComponent: () => import('./collections/visit/visit').then((m) => m.VisitPage),
      },
      {
        path: 'round',
        canActivate: [driverTypeGuard('VAN')],
        loadComponent: () => import('./transport/round').then((m) => m.RoundPage),
      },
      {
        path: 'trip',
        canActivate: [driverTypeGuard('INTERCITY')],
        loadComponent: () => import('./transport/trip').then((m) => m.TripPage),
      },
      {
        path: 'log-in-again',
        canActivate: [driverTypeGuard(null)],
        loadComponent: () => import('./log-in-again').then((m) => m.LogInAgain),
      },
      { path: '**', redirectTo: redirectToDriverHome },
    ],
  },
];
