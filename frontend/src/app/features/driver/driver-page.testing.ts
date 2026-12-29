import { fakeToken } from '../../core/auth/fake-token.testing';
import { DriverType } from '../../core/staff/staff.models';
import { PageForTests } from '../../shared/testing/page.testing';
import { driverRoutes } from './driver.routes';

export const DRIVER = '/v1/api/shipment/driver';
export const DELIVERIES = `${DRIVER}/deliveries`;
export const COLLECTIONS = `${DRIVER}/collections`;

/** A page of a driver, with the real layout and guards, before its lists are loaded. */
export function openDriverPage(url: string, driverType?: DriverType): Promise<PageForTests> {
  const token = fakeToken({ roles: ['DELIVERY_PERSON'], name: 'Mounir Motorbike', driverType });
  sessionStorage.setItem('trackflow.token', token);
  return PageForTests.open(url, [{ path: 'driver', children: driverRoutes }]);
}

/** The texts of an element, separated by spaces even when only the layout separates them. */
export function readingOf(element: Element): string {
  const texts = document.createTreeWalker(element, NodeFilter.SHOW_TEXT);
  const parts: string[] = [];
  while (texts.nextNode()) {
    parts.push(texts.currentNode.textContent ?? '');
  }
  return parts.join(' ').replace(/\s+/g, ' ').trim();
}
