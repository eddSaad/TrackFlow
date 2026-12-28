import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { routes } from '../../app.routes';
import { fakeToken } from '../../core/auth/fake-token.testing';
import { SessionStore } from '../../core/auth/session-store';
import { LanguageService } from '../../core/i18n/language.service';
import { TRANSLATIONS } from '../../core/i18n/translations.testing';
import { CITIES_URL } from '../../core/network/network-api';
import { FAKE_CITIES } from '../../core/network/network.testing';
import { PUBLIC_SHIPMENT_URL, PublicShipment } from '../../core/shipments/public-shipment-api';
import { PageForTests, textOf } from '../../shared/testing/page.testing';

const NUMBER = 'TF-20261227-4ECD94A2';
const API = PUBLIC_SHIPMENT_URL + NUMBER;
const en = TRANSLATIONS.en;

function parcel(changes: Partial<PublicShipment> = {}): PublicShipment {
  return {
    trackingNumber: NUMBER,
    status: 'IN_TRANSIT',
    originCityCode: 'MAR',
    destinationCityCode: 'CAS',
    expectedDeliveryDate: '2026-12-31',
    ...changes,
  };
}

describe('TrackPage', () => {
  let page: PageForTests;
  beforeEach(() => sessionStorage.clear());
  afterEach(() => page.backend.verify());

  async function open(url = '/track'): Promise<void> {
    page = await PageForTests.open(url, routes);
    await page.answer('GET', CITIES_URL, FAKE_CITIES);
  }

  async function search(text: string): Promise<void> {
    const field = page.element.querySelector('input')!;
    field.value = text;
    field.dispatchEvent(new Event('input'));
    await page.click(en.shipmentSearch.submit);
  }

  const url = () => TestBed.inject(Router).url;
  const result = () => textOf(page.element.querySelector('app-track-result')!);

  it('changes the URL with a search, and accepts spaces and small letters', async () => {
    await open();
    const field = page.element.querySelector('input');
    await search(' tf-20261227 4ecd94a2 '.replace(' 4', '-4'));

    expect(url()).toBe(`/track/${NUMBER}`);
    expect(page.element.querySelector('input')).toBe(field); // the same page, with its focus
    await page.answer('GET', API, parcel());
    expect(result()).toContain('Marrakech to Casablanca');
    expect(result()).toContain(NUMBER);
    expect(result()).toContain('31 December 2026');
    expect(page.element.textContent).toContain(en.track.more);
  });

  it('searches the number of the URL, also in small letters', async () => {
    await open(`/track/${NUMBER.toLowerCase()}`);

    await page.answer('GET', API, parcel());

    expect(result()).toContain(en.statuses.IN_TRANSIT);
  });

  it('shows one city when the parcel stays in it, and no date without a date', async () => {
    await open(`/track/${NUMBER}`);
    await page.answer(
      'GET',
      API,
      parcel({ destinationCityCode: 'MAR', status: 'DELIVERED', expectedDeliveryDate: null }),
    );

    expect(result()).toBe(`${NUMBER}${en.statuses.DELIVERED}${en.track.city} Marrakech`);
  });

  it.each([
    ['RETURNING', 'Going back to the sender'],
    ['RETURNED', 'Returned to the sender'],
    ['READY_TO_COLLECT', 'Ready to collect at the agency'],
  ] as const)('says %s with words for the recipient too', async (status, words) => {
    await open(`/track/${NUMBER}`);
    await page.answer('GET', API, parcel({ status }));

    expect(page.element.querySelector('app-status-badge')?.textContent?.trim()).toBe(words);
  });

  it('says that a number is unknown, and can search it again', async () => {
    await open(`/track/${NUMBER}`);
    await page.fail('GET', API, 404);
    expect(page.alert).toContain(en.track.notFound.title);
    expect(page.alert).toContain(en.track.notFound.text);

    await page.click(en.shipmentSearch.submit);
    await page.answer('GET', API, parcel());
    expect(result()).toContain(NUMBER);
  });

  it('can try again when the service is unavailable', async () => {
    await open(`/track/${NUMBER}`);
    await page.fail('GET', API, 503);
    expect(page.alert).toContain(en.track.unavailable.title);

    await page.click(en.track.retry);
    await page.answer('GET', API, parcel());
    expect(result()).toContain(NUMBER);
  });

  it('helps with an empty field, without a call', async () => {
    await open();
    await search('  ');

    expect(page.element.querySelector('#search-error')?.textContent).toBe(en.shipmentSearch.empty);
    expect(url()).toBe('/track');
  });

  it('works with an old session, which it neither uses nor ends', async () => {
    sessionStorage.setItem('trackflow.token', fakeToken({ roles: ['CUSTOMER'] }));
    await open(`/track/${NUMBER}`);
    expect(page.element.querySelector('header a')?.textContent).toBe(en.track.mySpace);

    const call = page.request('GET', API);
    expect(call.request.headers.has('Authorization')).toBe(false);
    call.flush(null, { status: 401, statusText: 'Unauthorized' });
    await page.settle();

    expect(url()).toBe(`/track/${NUMBER}`);
    expect(TestBed.inject(SessionStore).isActive()).toBe(true);
  });

  it('offers the login without a session, and speaks Arabic', async () => {
    await open(`/track/${NUMBER}`);
    await page.answer('GET', API, parcel());
    expect(page.element.querySelector('header a')?.getAttribute('href')).toBe('/login');

    TestBed.inject(LanguageService).use('ar');
    await page.settle();

    expect(document.documentElement.dir).toBe('rtl');
    expect(result()).toContain('من مراكش إلى الدار البيضاء');
  });
});
