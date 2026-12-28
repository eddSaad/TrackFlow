import { Routes } from '@angular/router';
import { ROLE_HOME } from './core/auth/auth.models';
import { loggedInGuard, redirectToHome, roleGuard } from './core/auth/auth.guards';
import { trackMatcher } from './features/track/track-matcher';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'activate',
    loadComponent: () => import('./features/auth/activate/activate').then((m) => m.Activate),
  },
  {
    path: 'set-password',
    loadComponent: () =>
      import('./features/auth/set-password/set-password').then((m) => m.SetPassword),
  },
  {
    matcher: trackMatcher,
    loadComponent: () => import('./features/track/track').then((m) => m.TrackPage),
  },
  {
    path: ROLE_HOME.ADMIN.slice(1),
    canActivate: [loggedInGuard, roleGuard('ADMIN')],
    loadChildren: () => import('./features/admin/admin.routes').then((m) => m.adminRoutes),
  },
  {
    path: ROLE_HOME.AGENT.slice(1),
    canActivate: [loggedInGuard, roleGuard('AGENT')],
    loadChildren: () => import('./features/agent/agent.routes').then((m) => m.agentRoutes),
  },
  {
    path: ROLE_HOME.DISPATCHER.slice(1),
    canActivate: [loggedInGuard, roleGuard('DISPATCHER')],
    loadChildren: () =>
      import('./features/dispatcher/dispatcher.routes').then((m) => m.dispatcherRoutes),
  },
  {
    path: ROLE_HOME.DELIVERY_PERSON.slice(1),
    canActivate: [loggedInGuard, roleGuard('DELIVERY_PERSON')],
    loadChildren: () => import('./features/driver/driver.routes').then((m) => m.driverRoutes),
  },
  {
    path: ROLE_HOME.CUSTOMER.slice(1),
    canActivate: [loggedInGuard, roleGuard('CUSTOMER')],
    loadChildren: () => import('./features/customer/customer.routes').then((m) => m.customerRoutes),
  },
  { path: '', pathMatch: 'full', redirectTo: redirectToHome },
  { path: '**', redirectTo: '' },
];
