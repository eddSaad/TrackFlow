import { TestBed } from '@angular/core/testing';
import { fakeToken } from '../../core/auth/fake-token.testing';
import { SessionStore } from '../../core/auth/session-store';
import { FAKE_CITIES } from '../../core/network/network.testing';
import { PageForTests } from '../../shared/testing/page.testing';
import { ArrivalsPage } from './arrivals/arrivals';
import { CollectionsPage } from './collections/collections';
import { HomesPage } from './homes/homes';
import { RoundsPage } from './rounds/rounds';
import { TripsPage } from './trips/trips';

export const DISPATCH = '/v1/api/shipment/dispatch';
export const HOMES = `${DISPATCH}/homes`;
export const COLLECTIONS = `${DISPATCH}/collections`;
export const RETURNS = `${HOMES}/returns`;
export const DRIVERS = '/v1/api/staff/drivers';

/** A page of a dispatcher of Marrakech, before its lists are loaded. */
export async function openDispatcherPage(url: string): Promise<PageForTests> {
  sessionStorage.clear();
  const page = await PageForTests.open(url, [
    { path: 'dispatcher/rounds', component: RoundsPage },
    { path: 'dispatcher/arrivals', component: ArrivalsPage },
    { path: 'dispatcher/trips', component: TripsPage },
    { path: 'dispatcher/homes', component: HomesPage },
    { path: 'dispatcher/collections', component: CollectionsPage },
  ]);
  TestBed.inject(SessionStore).start(fakeToken({ roles: ['DISPATCHER'], cityCode: 'MAR' }));
  await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
  return page;
}
