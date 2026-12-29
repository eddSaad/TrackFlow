import { fakeToken } from '../../../core/auth/fake-token.testing';
import { NewCollection } from '../../../core/collections/collection.models';
import { fakeCollection } from '../../../core/collections/collections.testing';
import { LANGUAGES } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES, FAKE_REGIONS, GUELIZ, MAARIF } from '../../../core/network/network.testing';
import { FAKE_QUOTE } from '../../../core/shipments/shipment.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { NewCollectionPage } from './new-collection';

const URL = 'agent/collections/new';
const NETWORK = '/v1/api/network';
const SEARCH = '/v1/api/customer/search';
const QUOTE = '/v1/api/shipment/agent/quote';
const CREATE = '/v1/api/shipment/agent/collections';
const texts = TRANSLATIONS.en;
const en = texts.agent.collections;
const OMAR = {
  id: 'customer-1',
  firstName: 'Omar',
  lastName: 'Client',
  phone: '+212600000002',
  email: null,
};
const HOME_QUOTE = {
  ...FAKE_QUOTE,
  price: { ...FAKE_QUOTE.price, homeCollection: 20, total: 96 },
};

describe('NewCollectionPage', () => {
  let page: PageForTests;

  async function openAt(now: string, agencyId: string | undefined = GUELIZ.id): Promise<void> {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date(now) });
    sessionStorage.setItem('trackflow.token', fakeToken({ agencyId }));
    page = await PageForTests.open(`/${URL}`, [
      { path: URL, component: NewCollectionPage },
      { path: 'agent/collections', children: [] },
    ]);
  }

  /** Monday 27 July 2026, 10:00 in Morocco. */
  async function open(now = '2026-07-27T09:00:00Z'): Promise<void> {
    await openAt(now);
    page.request('GET', `${NETWORK}/regions`).flush(FAKE_REGIONS);
    page.request('GET', `${NETWORK}/cities`).flush(FAKE_CITIES);
    await page.answer('GET', `${NETWORK}/agencies/${GUELIZ.id}`, GUELIZ);
  }

  async function findOmar(): Promise<void> {
    await page.fill({ 'id-number': 'CL200001' });
    await page.click(texts.agent.create.find);
    await page.answer('POST', SEARCH, OMAR);
  }

  async function chooseAgency(): Promise<void> {
    await page.fill({ region: 'CS', city: 'CAS' });
    await page.answer('GET', `${NETWORK}/agencies`, [MAARIF]);
    await page.fill({ agency: MAARIF.id });
  }

  async function fillAll(): Promise<void> {
    await findOmar();
    await page.fill({ 'collection-address': ' 5 rue de la Collecte ', 'visit-day': '2026-07-28' });
    await page.choose('MORNING');
    await page.choose('moreThan20');
    await page.fill({ 'recipient-name': ' Hind Recipient ', 'recipient-phone': '0611111111' });
    await chooseAgency();
    await page.answer('POST', QUOTE, HOME_QUOTE);
  }

  const submit = (label = en.form.submit) => page.click(label);
  const days = () =>
    [...page.element.querySelectorAll<HTMLOptionElement>('#visit-day option')]
      .map(({ value }) => value)
      .filter(Boolean);
  const halfDays = () =>
    [...page.element.querySelectorAll<HTMLInputElement>('input[type=radio]')]
      .map(({ value }) => value)
      .filter((value) => ['MORNING', 'AFTERNOON'].includes(value));
  const tell = () => textOf(page.element.querySelector('app-tell-sender')!);

  beforeEach(() => sessionStorage.clear());

  afterEach(() => {
    page.backend.verify();
    vi.useRealTimers();
  });

  it('explains that the account has no agency', async () => {
    await openAt('2026-07-27T09:00:00Z', '');

    expect(page.element.textContent).toContain(texts.agent.noAgency.title);
    expect(page.element.querySelector('form')).toBeNull();
  });

  it('records the request, then says when the driver comes', async () => {
    await open();
    expect(page.element.querySelector('#collection-address-hint')?.textContent?.trim()).toBe(
      'In Marrakech',
    );
    await fillAll();
    await submit();

    const { request } = await page.answer('POST', CREATE, fakeCollection('c1'));
    expect(request.body).toEqual({
      requestId: expect.stringMatching(/^[0-9a-f-]{36}$/) as string,
      sender: {
        idType: 'CIN',
        idNumber: 'CL200001',
        firstName: 'Omar',
        lastName: 'Client',
        phone: '+212600000002',
        email: null,
      },
      collectionAddress: '5 rue de la Collecte',
      recipient: { name: 'Hind Recipient', phone: '0611111111', email: null },
      destinationAgencyId: MAARIF.id,
      deliveryMode: 'AGENCY',
      streetAddress: null,
      visitDay: '2026-07-28',
      halfDay: 'MORNING',
      moreThan20Kg: true,
    });
    const text = textOf(page.element.querySelector('app-collection-created')!);
    expect(text).toContain('28 December 2099');
    expect(text).toContain('Morning, 9:00 to 13:00');
    expect(text).toContain(en.created.number);
    expect(document.activeElement?.textContent).toBe(en.created.title);

    await page.click(en.created.another);
    expect(page.value('collection-address')).toBe('');
  });

  it('never records two requests: one click at a time, and the same id after a failure', async () => {
    await open();
    await fillAll();
    const button = page.element.querySelector<HTMLButtonElement>('[type=submit]')!;
    button.click();
    button.click();
    await page.settle();
    const first = page.request('POST', CREATE);
    first.flush({}, { status: 503, statusText: 'Error' });
    await page.settle();
    expect(page.alert).toContain(en.form.unknownResult.text);
    expect(page.value('collection-address')).toBe(' 5 rue de la Collecte ');

    await submit();
    const { request } = await page.answer('POST', CREATE, fakeCollection('c1'));
    expect((request.body as NewCollection).requestId).toBe(
      (first.request.body as NewCollection).requestId,
    );
  });

  it.each([
    [409, en.form.refused.text],
    [400, en.form.invalid.text],
  ])('explains a %i, and keeps the form', async (status, text) => {
    await open();
    await fillAll();
    await submit();
    await page.fail('POST', CREATE, status);

    expect(page.alert).toContain(text);
    expect(page.value('collection-address')).toBe(' 5 rue de la Collecte ');
  });

  it('moves the focus to the first error', async () => {
    await open();
    await submit();
    expect(document.activeElement?.id).toBe('id-number');

    await findOmar();
    await submit();
    expect(document.activeElement?.id).toBe('collection-address');
  });

  it('tells the lowest price of a home collection, and what the driver asks', async () => {
    await open();
    expect(tell()).toContain(en.tell.empty);
    await chooseAgency();
    const { request } = await page.answer('POST', QUOTE, HOME_QUOTE);

    expect(request.body).toEqual({
      destinationAgencyId: MAARIF.id,
      deliveryMode: 'AGENCY',
      weightKg: 5,
      collectedAtHome: true,
    });
    for (const part of [
      'Price from 96 MAD',
      'Home collection20 MAD',
      en.tell.weighed,
      en.tell.prepare,
      en.tell.noPayment,
    ]) {
      expect(tell()).toContain(part);
    }
  });

  it.each(LANGUAGES)('has all its texts in %s', async (language) => {
    await open();
    await page.use(language);
    await submit(TRANSLATIONS[language].agent.collections.form.submit);

    expect(page.missingTexts).toEqual([]);
  });

  it('can ask for the price again', async () => {
    await open();
    await chooseAgency();
    await page.fail('POST', QUOTE, 503);
    expect(page.alert).toContain(texts.apiErrors.unavailable.title);

    await page.click(texts.agent.create.retry);
    await page.answer('POST', QUOTE, HOME_QUOTE);
    expect(page.alert).toBeUndefined();
  });

  it('offers a week without Sunday', async () => {
    await open();
    expect(days()).toEqual([
      '2026-07-27',
      '2026-07-28',
      '2026-07-29',
      '2026-07-30',
      '2026-07-31',
      '2026-08-01',
      '2026-08-03',
    ]);
  });

  it('does not offer a half-day that is over, and forgets it when the day changes', async () => {
    await open('2026-07-27T12:00:00Z'); // 13:00 in Morocco
    await page.fill({ 'visit-day': '2026-07-28' });
    await page.choose('MORNING');
    expect(halfDays()).toEqual(['MORNING', 'AFTERNOON']);

    await page.fill({ 'visit-day': '2026-07-27' });
    expect(halfDays()).toEqual(['AFTERNOON']);
    expect(page.element.querySelector('input[value=AFTERNOON]:checked')).toBeNull();
  });

  it('uses the day of Morocco near midnight', async () => {
    await open('2026-07-27T23:30:00Z'); // Tuesday 00:30 in Morocco

    expect(days()[0]).toBe('2026-07-28');
    expect(days().at(-1)).toBe('2026-08-04');
  });
});
