import { Routes } from '@angular/router';

export const dispatcherRoutes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./dispatcher-layout/dispatcher-layout').then((m) => m.DispatcherLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'rounds' },
      {
        path: 'rounds',
        loadComponent: () => import('./rounds/rounds').then((m) => m.RoundsPage),
      },
      {
        path: 'arrivals',
        loadComponent: () => import('./arrivals/arrivals').then((m) => m.ArrivalsPage),
      },
      {
        path: 'trips',
        loadComponent: () => import('./trips/trips').then((m) => m.TripsPage),
      },
      {
        path: 'homes',
        loadComponent: () => import('./homes/homes').then((m) => m.HomesPage),
      },
      {
        path: 'collections',
        loadComponent: () => import('./collections/collections').then((m) => m.CollectionsPage),
      },
    ],
  },
];
