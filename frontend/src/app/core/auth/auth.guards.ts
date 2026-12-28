import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { Role, ROLE_HOME } from './auth.models';
import { SessionStore } from './session-store';

// These guards only improve navigation. The backend enforces the access rights.

export const loggedInGuard: CanActivateFn = (_route, { url }) =>
  inject(SessionStore).isActive() ||
  inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl: url } });

export function roleGuard(requiredRole: Role): CanActivateFn {
  return () => inject(SessionStore).role() === requiredRole || redirectToHome();
}

export function redirectToHome(): UrlTree {
  const session = inject(SessionStore);
  const role = session.role();
  const path = role && session.isActive() ? ROLE_HOME[role] : '/login';
  return inject(Router).createUrlTree([path]);
}
