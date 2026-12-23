import { Routes } from '@angular/router';

export const adminRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./admin-layout/admin-layout').then((m) => m.AdminLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'agencies' },
      {
        path: 'agencies',
        loadComponent: () => import('./agencies/agencies').then((m) => m.AgenciesPage),
      },
      {
        path: 'staff',
        loadComponent: () => import('./staff/staff').then((m) => m.StaffListPage),
      },
    ],
  },
];
