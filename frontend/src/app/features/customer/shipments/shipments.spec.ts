import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { LanguageService } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { CITIES_URL } from '../../../core/network/network-api';
import { FAKE_CITIES } from '../../../core/network/network.testing';
import { ParcelToTakeBack, SentShipments } from '../../../core/shipments/customer-shipment.models';
import { fakeSent, fakeSentShipments } from '../../../core/shipments/customer-shipment.testing';
import { Settlement } from '../../../core/shipments/settlement';
import { FAKE_NUMBER, REFUND, RETURN_FEE } from '../../../core/shipments/shipment.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { ShipmentsPage } from './shipments';

const API = '/v1/api/shipment/client';
const en = TRANSLATIONS.en;
const texts = en.customer.shipments;

describe('ShipmentsPage', () => {
  let page: PageForTests;
  afterEach(() => page.backend.verify());

  async function answer(body: SentShipments): Promise<string> {
    return (await page.answer('GET', API, body)).request.params.toString();
  }

  async function open(body: SentShipments, query = ''): Promise<string> {
    page = await PageForTests.open(`/customer/shipments${query}`, [
      { path: 'customer/shipments', component: ShipmentsPage },
    ]);
    await page.answer('GET', CITIES_URL, FAKE_CITIES);
    return answer(body);
  }

  const url = () => TestBed.inject(Router).url;
  const pressed = () => page.element.querySelector('[aria-pressed=true]')?.textContent?.trim();
  const notices = () => [...page.element.querySelectorAll('app-take-back-notice')].map(textOf);
  const waiting = (number: string, settlement: Settlement): ParcelToTakeBack => ({
    trackingNumber: number,
    agency: { agencyName: 'Guéliz', cityCode: 'MAR' },
    settlement,
  });

  it('filters by group and goes back to the first page', async () => {
    expect(await open(fakeSentShipments([fakeSent('IN_TRANSIT')]), '?page=2')).toBe(
      'group=ALL&page=1&size=20',
    );
    expect(pressed()).toBe('All (9)');

    await page.click('Returned or canceled (3)');
    expect(url()).toBe('/customer/shipments?group=RETURNED_OR_CANCELED');
    expect(await answer(fakeSentShipments([fakeSent('CANCELED')]))).toBe(
      'group=RETURNED_OR_CANCELED&page=0&size=20',
    );
    expect(pressed()).toBe('Returned or canceled (3)');

    await page.click('All (9)');
    expect(url()).toBe('/customer/shipments');
    await answer(fakeSentShipments([]));
  });

  it('keeps the group when the page changes', async () => {
    const many = { totalElements: 25, totalPages: 2 };
    await open(fakeSentShipments([fakeSent('DELIVERED')], many), '?group=DELIVERED');

    await page.click(en.pages.next);
    expect(url()).toBe('/customer/shipments?group=DELIVERED&page=2');
    expect(await answer(fakeSentShipments([fakeSent('DELIVERED')], many))).toContain('page=1');
    expect(page.buttons(en.pages.next)[0].disabled).toBe(true);

    await page.click(en.pages.previous);
    expect(url()).toBe('/customer/shipments?group=DELIVERED');
    await answer(fakeSentShipments([], many));
  });

  it.each(['?group=NOPE&page=abc', '?page=-1', '?page=99999999999'])(
    'reads %s as the first page of all the shipments',
    async (query) => {
      expect(await open(fakeSentShipments([]), query)).toBe('group=ALL&page=0&size=20');
    },
  );

  it.each([
    [fakeSent('RECEIVED_AT_AGENCY'), 'Received at agency', 'Expected 26 December'],
    [fakeSent('IN_TRANSIT'), 'On the road', 'Expected 26 December'],
    [
      fakeSent('DELIVERY_FAILED', { failureReason: 'ABSENT' }),
      'Delivery failed',
      'New try 26 December',
    ],
    [
      fakeSent('DELIVERY_FAILED', { failureReason: 'REFUSED' }),
      'Delivery failed',
      'Delivery failed, 20 December',
    ],
    [fakeSent('READY_TO_COLLECT'), 'Ready to collect', 'Ready to collect, 20 December'],
    [fakeSent('DELIVERED'), 'Delivered', 'Delivered, 20 December'],
    [fakeSent('RETURNING'), 'Coming back to you', 'Coming back to you, 20 December'],
    [fakeSent('RETURNED'), 'Ready to take back', 'Ready to take back, 20 December'],
    [fakeSent('RETURNED', { givenBack: true }), 'Taken back', 'Taken back'],
    [fakeSent('CANCELED', { givenBack: true }), 'Taken back', 'Taken back'],
  ])('shows a line %#', async (shipment, status, date) => {
    await open(fakeSentShipments([shipment]));

    const cells = [...page.rows[0].querySelectorAll('th, td')].map(textOf);
    expect(cells).toEqual([FAKE_NUMBER, 'Hind Recipient', 'Maârif, Casablanca', status, date]);
    expect(page.rows[0].querySelector('a')?.getAttribute('href')).toBe(
      `/customer/shipments/${FAKE_NUMBER}`,
    );
  });

  it('says what to bring for a fee, a refund and nothing', async () => {
    const toTakeBack = [
      waiting('TF-1', RETURN_FEE),
      waiting('TF-2', REFUND),
      waiting('TF-3', { type: 'REFUND', amount: 0 }),
    ];
    await open(fakeSentShipments([fakeSent('RETURNED')], { toTakeBack }));

    const title = 'A parcel is waiting for you at the agency Guéliz, Marrakech.';
    expect(notices()).toEqual([
      `${title}Bring your ID card and 35 MAD in cash for the return. See the parcel TF-1`,
      `${title}Bring your ID card. You get 27 MAD back. See the parcel TF-2`,
      `${title}Bring your ID card. There is nothing to pay. See the parcel TF-3`,
    ]);
    expect(page.element.querySelector('app-take-back-list a')?.getAttribute('href')).toBe(
      '/customer/shipments/TF-1',
    );
    expect(page.element.querySelector('.others')).toBeNull();
  });

  it('shows 3 notices, then the number of the others', async () => {
    const toTakeBack = ['1', '2', '3', '4', '5'].map((id) => waiting(`TF-${id}`, REFUND));
    await open(fakeSentShipments([fakeSent('CANCELED')], { toTakeBack }));

    expect(notices()).toHaveLength(3);
    expect(page.element.querySelector('.others')?.textContent).toContain('2 other parcels');
  });

  it('says that nothing was sent yet, without filters', async () => {
    const counts = { all: 0, onTheWay: 0, delivered: 0, returnedOrCanceled: 0 };
    await open(fakeSentShipments([], { counts, totalPages: 0 }));

    expect(page.element.textContent).toContain(texts.none.title);
    expect(page.element.querySelector('app-choice-buttons')).toBeNull();
  });

  it('says that a filter has no shipment, and keeps the filters', async () => {
    await open(fakeSentShipments([], { totalPages: 0 }), '?group=DELIVERED');

    expect(page.element.textContent).toContain(texts.emptyGroup);
    expect(pressed()).toBe('Delivered (4)');
  });

  it('goes back from a page that no longer exists', async () => {
    await open(fakeSentShipments([], { totalElements: 5 }), '?page=7');
    expect(page.element.textContent).toContain(texts.emptyPage);

    await page.click(en.pages.previous);
    expect(url()).toBe('/customer/shipments');
    await answer(fakeSentShipments([]));
  });

  it('loads, fails, then tries again', async () => {
    page = await PageForTests.open('/s', [{ path: 's', component: ShipmentsPage }]);
    await page.answer('GET', CITIES_URL, FAKE_CITIES);
    expect(page.element.textContent).toContain(texts.loading);

    await page.fail('GET', API, 503);
    expect(page.alert).toContain(texts.unavailable.title);

    await page.click(texts.retry);
    await answer(fakeSentShipments([fakeSent('DELIVERED')]));
    expect(page.rows).toHaveLength(1);
  });

  it('speaks Arabic', async () => {
    await open(fakeSentShipments([fakeSent('RETURNED')]));
    TestBed.inject(LanguageService).use('ar');
    await page.settle();

    expect(page.element.querySelector('h1')?.textContent).toBe('شحناتي');
    expect(page.rows[0].textContent).toContain('الدار البيضاء');
  });
});
