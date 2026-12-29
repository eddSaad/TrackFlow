import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { SessionStore } from '../../core/auth/session-store';
import { DriverType } from '../../core/staff/staff.models';

export const DELIVERIES_URL = '/driver/deliveries';
export const COLLECTIONS_URL = '/driver/collections';
export const ROUND_URL = '/driver/round';
const TRIP_URL = '/driver/trip';
const LOG_IN_AGAIN_URL = '/driver/log-in-again';

const DRIVER_HOME: Record<DriverType, string> = {
  MOTORBIKE: DELIVERIES_URL,
  VAN: ROUND_URL,
  INTERCITY: TRIP_URL,
};

export function redirectToDriverHome(): UrlTree {
  const type = inject(SessionStore).driverType();
  return inject(Router).createUrlTree([type ? DRIVER_HOME[type] : LOG_IN_AGAIN_URL]);
}

/** Null stands for a token without the type. */
export function driverTypeGuard(...types: (DriverType | null)[]): CanActivateFn {
  return () => types.includes(inject(SessionStore).driverType()) || redirectToDriverHome();
}
