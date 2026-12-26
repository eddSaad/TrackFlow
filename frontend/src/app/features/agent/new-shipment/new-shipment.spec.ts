import { TestRequest } from '@angular/common/http/testing';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES, FAKE_REGIONS, GUELIZ, MAARIF } from '../../../core/network/network.testing';
import { NewShipment, Shipment } from '../../../core/shipments/shipment.models';
import { FAKE_NUMBER, FAKE_QUOTE, fakeShipment } from '../../../core/shipments/shipment.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { NewShipmentPage } from './new-shipment';

const URL = '/agent/shipments/new';
const NETWORK = '/v1/api/network';
const SEARCH = '/v1/api/customer/search';
const CREATE = '/v1/api/shipment/agent';
const QUOTE = `${CREATE}/quote`;
const QUOTE_DELAY_MS = 400;

const en = TRANSLATIONS.en;
const text = en.agent.create;
const OMAR = {
  id: 'customer-1',
  firstName: 'Omar',
  lastName: 'Client',
  phone: '+212600000002',
  email: 'omar@example.com',
};
const RECIPIENT = { 'recipient-name': ' Hind Recipient ', 'recipient-phone': '0611111111' };

describe('NewShipmentPage', () => {
  let page: PageForTests;

  beforeEach(() => {
    // Only the delay of the quote uses setInterval: Angular keeps its real timers.
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    sessionStorage.clear();
  });

  afterEach(() => {
    page.backend.verify();
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  async function openAs(agencyId?: string): Promise<void> {
    sessionStorage.setItem('trackflow.token', fakeToken({ agencyId }));
    page = await PageForTests.open(URL, [{ path: URL.slice(1), component: NewShipmentPage }]);
  }

  async function open(): Promise<void> {
    await openAs(GUELIZ.id);
    page.request('GET', `${NETWORK}/regions`).flush(FAKE_REGIONS);
    page.request('GET', `${NETWORK}/cities`).flush(FAKE_CITIES);
    await page.answer('GET', `${NETWORK}/agencies/${GUELIZ.id}`, GUELIZ);
  }

  async function searchCustomer(idNumber = 'CL200001'): Promise<void> {
    await page.fill({ 'id-number': idNumber });
    await page.click(text.find);
  }

  async function findOmar(customer: object = OMAR): Promise<void> {
    await searchCustomer();
    await page.answer('POST', SEARCH, customer);
  }

  async function chooseAgency(agency = MAARIF): Promise<void> {
    const city = FAKE_CITIES.find(({ code }) => code === agency.cityCode)!;
    await page.fill({ region: city.regionCode, city: city.code });
    const request = await page.answer('GET', `${NETWORK}/agencies`, [agency]);
    expect(request.request.params.get('city')).toBe(city.code);
    await page.fill({ agency: agency.id });
  }

  async function waitForQuote(): Promise<TestRequest> {
    vi.advanceTimersByTime(QUOTE_DELAY_MS);
    await page.settle();
    return page.request('POST', QUOTE);
  }

  async function waitForNoQuote(): Promise<void> {
    vi.advanceTimersByTime(QUOTE_DELAY_MS * 2);
    await page.settle();
    page.backend.expectNone(QUOTE);
  }

  async function answerQuote(): Promise<void> {
    (await waitForQuote()).flush(FAKE_QUOTE);
    await page.settle();
  }

  /** A complete form, with its price. */
  async function fillAll(mode: 'AGENCY' | 'HOME' = 'AGENCY'): Promise<void> {
    await findOmar();
    await page.fill(RECIPIENT);
    await chooseAgency();
    await page.choose(mode);
    if (mode === 'HOME') {
      await page.fill({ 'street-address': ' 12 rue des Tests ' });
    }
    await page.fill({ weight: '12' });
    await answerQuote();
    cashBox()!.click();
    await page.settle();
  }

  const cashBox = () =>
    page.element.querySelector<HTMLInputElement>('app-cash-payment input[type=checkbox]');
  const submitButton = () => page.element.querySelector<HTMLButtonElement>('[type=submit]')!;
  const has = (id: string) => page.element.querySelector(`#${id}`) !== null;
  const error = (id: string) => page.element.querySelector(`#${id}-error`)?.textContent;
  const panel = () => page.element.querySelector('app-price-panel')!.textContent;
  const senderResult = () => page.element.querySelector('app-sender-section .result')?.textContent;

  async function submit(): Promise<void> {
    submitButton().click();
    await page.settle();
  }

  async function answerCreation(status = 201, shipment: Shipment = fakeShipment()) {
    const request = page.request('POST', CREATE);
    request.flush(shipment, { status, statusText: 'Answer' });
    await page.settle();
    return request.request.body as NewShipment;
  }

  describe('agent without an agency', () => {
    it('sees why, and no request is sent', async () => {
      await openAs();

      expect(page.element.textContent).toContain(en.agent.noAgency.title);
      expect(page.element.textContent).toContain(en.agent.noAgency.text);
      expect(page.element.querySelector('form')).toBeNull();
    });
  });

  describe('sender', () => {
    beforeEach(open);

    it('sends the ID in the body, and fills in a known customer', async () => {
      await page.fill({ 'id-type': 'PASSPORT' });
      await searchCustomer(' CL200001 ');
      const { request } = await page.answer('POST', SEARCH, OMAR);

      expect(request.body).toEqual({ idType: 'PASSPORT', idNumber: 'CL200001' });
      expect(senderResult()).toContain('Omar Client is already a customer.');
      expect(has('first-name')).toBe(false);
      expect(page.value('sender-phone')).toBe(OMAR.phone);
      expect(page.value('sender-email')).toBe(OMAR.email);
      expect(page.element.textContent).toContain(text.savedEmailHint);
    });

    it('does not promise to keep an email when none is saved', async () => {
      await findOmar({ ...OMAR, email: null });

      expect(page.value('sender-email')).toBe('');
      expect(page.element.textContent).not.toContain(text.savedEmailHint);
    });

    it('on a 404, asks for a new customer', async () => {
      await searchCustomer();
      await page.fail('POST', SEARCH, 404);

      expect(senderResult()).toContain(text.new.title);
      for (const id of ['first-name', 'last-name', 'sender-phone', 'sender-email']) {
        expect(page.value(id)).toBe('');
      }
      expect(page.alert).toBeUndefined();
    });

    it('keeps the typed name when a new customer is searched twice', async () => {
      await searchCustomer();
      await page.fail('POST', SEARCH, 404);
      await page.fill({ 'first-name': 'Nora' });

      await page.click(text.find);
      await page.fail('POST', SEARCH, 404);

      expect(page.value('first-name')).toBe('Nora');
    });

    it('on an error, shows it and can search again', async () => {
      await searchCustomer();
      await page.fail('POST', SEARCH, 503);
      expect(page.alert).toContain(en.apiErrors.unavailable.title);
      expect(has('sender-phone')).toBe(false);

      await page.click(text.find);
      await page.answer('POST', SEARCH, OMAR);
      expect(page.alert).toBeUndefined();
      expect(has('sender-phone')).toBe(true);
    });

    it('searches with Enter, without sending the form', async () => {
      await page.fill({ 'id-number': 'CL200001' });
      const enter = new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true });
      page.element.querySelector('#id-number')!.dispatchEvent(enter);
      await page.settle();

      expect(enter.defaultPrevented).toBe(true);
      await page.answer('POST', SEARCH, OMAR);
    });

    it('does not search without an ID', async () => {
      await page.click(text.find);

      expect(error('id-number')).toBe(en.validation.required);
    });

    it.each([{ 'id-number': 'CL200002' }, { 'id-type': 'PASSPORT' }] as Record<string, string>[])(
      'forgets the customer when the ID changes: %o',
      async (change) => {
        await findOmar();
        await page.fill(change);

        expect(senderResult()?.trim()).toBe('');
        expect(has('sender-phone')).toBe(false);
      },
    );

    it('ignores a late answer for an older ID', async () => {
      await searchCustomer('CL200001');
      const late = page.request('POST', SEARCH);
      await page.fill({ 'id-number': 'CL200002' });

      expect(late.cancelled).toBe(true);
      expect(has('sender-phone')).toBe(false);
      expect(page.buttons(text.find)[0].disabled).toBe(false);
    });
  });

  describe('destination', () => {
    beforeEach(open);

    it('offers the cities of the region, and clears the fields after a change', async () => {
      await chooseAgency();
      expect(page.options('agency')).toEqual([text.choose, 'Maârif']);

      await page.fill({ region: 'MS' });

      expect(page.options('city')).toEqual([text.choose, 'Marrakech', 'Safi']);
      expect(page.value('city')).toBe('');
      expect(page.value('agency')).toBe('');
      expect(page.options('agency')).toEqual([text.choose]);
    });

    it('says when a city has no active agency', async () => {
      await page.fill({ region: 'MS', city: 'SAF' });
      await page.answer('GET', `${NETWORK}/agencies`, []);

      expect(page.element.querySelector('#agency-hint')?.textContent).toBe(text.noAgencyInCity);
    });

    it('can load the agencies again after an error', async () => {
      await page.fill({ region: 'MS', city: 'SAF' });
      await page.fail('GET', `${NETWORK}/agencies`, 503);
      expect(page.alert).toContain(en.apiErrors.unavailable.title);

      await page.click(text.retry);
      await page.answer('GET', `${NETWORK}/agencies`, [GUELIZ]);
      expect(page.alert).toBeUndefined();
    });

    it('refuses to collect at the agency of the agent, but delivers from it', async () => {
      await page.fill({ weight: '12' });
      await chooseAgency(GUELIZ);
      page.element.querySelector('#agency')!.dispatchEvent(new Event('blur'));
      await page.settle();
      expect(error('agency')).toBe(en.validation.ownAgency);
      await waitForNoQuote();

      await page.choose('HOME');
      expect(error('agency')).toBeUndefined();
      expect((await waitForQuote()).request.body).toEqual({
        destinationAgencyId: GUELIZ.id,
        deliveryMode: 'HOME',
        weightKg: 12,
      });
    });
  });

  it('can load the places again after an error', async () => {
    await openAs(GUELIZ.id);
    page.request('GET', `${NETWORK}/regions`).flush(FAKE_REGIONS);
    page.request('GET', `${NETWORK}/cities`).flush(FAKE_CITIES);
    await page.fail('GET', `${NETWORK}/agencies/${GUELIZ.id}`, 503);
    expect(has('region')).toBe(false);

    await page.click(text.retry);
    page.request('GET', `${NETWORK}/regions`).flush(FAKE_REGIONS);
    page.request('GET', `${NETWORK}/cities`).flush(FAKE_CITIES);
    await page.answer('GET', `${NETWORK}/agencies/${GUELIZ.id}`, GUELIZ);
    expect(has('region')).toBe(true);
    expect(panel()).toContain('Marrakech');
    expect(panel()).toContain('Guéliz');
  });

  describe('weight', () => {
    beforeEach(async () => {
      await open();
      await chooseAgency();
    });

    it.each([
      ['', en.validation.required],
      ['0', en.validation.notPositive],
      ['-1', en.validation.notPositive],
      ['100.01', en.validation.tooHeavy],
      ['5.123', en.validation.tooManyDecimals],
    ])('refuses "%s"', async (weight, message) => {
      await page.fill({ weight });
      page.element.querySelector('#weight')!.dispatchEvent(new Event('blur'));
      await page.settle();

      expect(error('weight')).toBe(message);
      await waitForNoQuote();
    });

    it.each(['0.01', '5.25', '100'])('accepts "%s"', async (weight) => {
      await page.fill({ weight });

      const { request } = await waitForQuote();
      expect((request.body as NewShipment).weightKg).toBe(Number(weight));
    });
  });

  describe('price', () => {
    beforeEach(async () => {
      await open();
      await chooseAgency();
      await page.fill({ weight: '12' });
    });

    it('asks after a delay, and shows each part of the answer', async () => {
      vi.advanceTimersByTime(QUOTE_DELAY_MS - 1);
      page.backend.expectNone(QUOTE);
      expect(panel()).toContain(en.agent.price.loading);

      await answerQuote();

      const shown = panel();
      for (const part of ['25 MAD', '10 MAD', '21 MAD', '20 MAD', '76 MAD', '285 km']) {
        expect(shown).toContain(part);
      }
      expect(shown).toContain('Monday, 28 December 2026');
      expect(shown).toContain('Casablanca');
    });

    it('sends one request for quick changes', async () => {
      await page.fill({ weight: '13' });
      await page.fill({ weight: '14' });

      const { request } = await waitForQuote();
      expect((request.body as NewShipment).weightKg).toBe(14);
    });

    it('cancels the old request, and removes the old price at once', async () => {
      await answerQuote();
      await page.fill({ weight: '13' });
      expect(panel()).not.toContain('76 MAD');
      expect(submitButton().disabled).toBe(true);

      const old = await waitForQuote();
      await page.fill({ weight: '14' });
      expect(old.cancelled).toBe(true);
      await answerQuote();
      expect(submitButton().disabled).toBe(false);
    });

    it('keeps the price when another field changes', async () => {
      await answerQuote();
      await page.fill(RECIPIENT);

      expect(panel()).toContain('76 MAD');
      await waitForNoQuote();
    });

    it('shows an error, and can try again', async () => {
      (await waitForQuote()).flush(null, { status: 503, statusText: 'Error' });
      await page.settle();
      expect(page.alert).toContain(en.apiErrors.unavailable.title);
      expect(submitButton().disabled).toBe(true);

      await page.click(text.retry);
      await answerQuote();
      expect(page.alert).toBeUndefined();
      expect(panel()).toContain('76 MAD');
    });

    it('on a 409, says that the agency is deactivated', async () => {
      (await waitForQuote()).flush(null, { status: 409, statusText: 'Error' });
      await page.settle();

      expect(page.alert).toContain(en.agent.price.agencyClosed.title);
      expect(page.alert).toContain(en.agent.price.agencyClosed.text);
    });
  });

  describe('sending', () => {
    beforeEach(open);

    it('needs a price', async () => {
      expect(submitButton().disabled).toBe(true);
      page.element.querySelector('form')!.dispatchEvent(new Event('submit'));
      await page.settle();
      page.backend.expectNone(CREATE);
    });

    it('needs a customer that was searched', async () => {
      await fillAll();
      await page.fill({ 'id-number': 'CL200002' });
      await submit();

      expect(page.alert).toContain(text.findFirst);
      page.backend.expectNone(CREATE);
    });

    it('shows the errors next to the fields', async () => {
      await fillAll();
      await page.fill({
        'recipient-name': 'a'.repeat(201),
        'recipient-phone': '06 11 11 11 11',
        'recipient-email': 'not-an-email',
      });
      await submit();

      expect(error('recipient-name')).toBe(en.validation.maxLength.replace('{{max}}', '200'));
      expect(error('recipient-phone')).toBe(en.validation.phone);
      expect(error('recipient-email')).toBe(en.validation.email);
      page.backend.expectNone(CREATE);
    });

    it('sends the exact body for a collection at the agency', async () => {
      await fillAll('HOME');
      await page.choose('AGENCY');
      await answerQuote();
      cashBox()!.click();
      await page.fill({ 'sender-email': '' });
      await submit();

      expect(await answerCreation()).toEqual({
        requestId: expect.stringMatching(/^[0-9a-f-]{36}$/) as string,
        sender: {
          idType: 'CIN',
          idNumber: 'CL200001',
          firstName: 'Omar',
          lastName: 'Client',
          phone: '+212600000002',
          email: null,
        },
        recipient: { name: 'Hind Recipient', phone: '0611111111', email: null },
        destinationAgencyId: MAARIF.id,
        deliveryMode: 'AGENCY',
        streetAddress: null,
        weightKg: 12,
        cashReceived: 76,
      });
    });

    it('sends the address and the emails for a home delivery', async () => {
      await fillAll('HOME');
      await page.fill({ 'recipient-email': ' hind@example.com ' });
      await submit();

      expect(await answerCreation()).toMatchObject({
        deliveryMode: 'HOME',
        streetAddress: '12 rue des Tests',
        sender: { email: 'omar@example.com' },
        recipient: { email: 'hind@example.com' },
      });
    });

    it('needs an address for a home delivery', async () => {
      await fillAll('HOME');
      await page.fill({ 'street-address': '  ' });
      await submit();

      expect(error('street-address')).toBe(en.validation.required);
    });

    it('sends one request on a double click', async () => {
      await fillAll();
      submitButton().click();
      submitButton().click();
      await page.settle();

      expect(submitButton().disabled).toBe(true);
      await answerCreation();
    });

    it.each([
      [400, en.apiErrors.invalid],
      [409, text.otherName],
      [500, en.apiErrors.unexpected],
      [503, text.unknownResult],
      [504, text.unknownResult],
    ])('on a %i, shows a message and keeps what was typed', async (status, message) => {
      await fillAll('HOME');
      await submit();
      await page.fail('POST', CREATE, status);

      expect(page.alert).toContain(message.title);
      expect(page.alert).toContain(message.text);
      expect(page.value('id-number')).toBe('CL200001');
      expect(page.value('recipient-phone')).toBe('0611111111');
      expect(page.value('street-address')).toBe(' 12 rue des Tests ');
      expect(submitButton().disabled).toBe(false);
    });

    it('without an answer, says that the result is not known', async () => {
      await fillAll();
      await submit();
      page.request('POST', CREATE).error(new ProgressEvent('error'));
      await page.settle();

      expect(page.alert).toContain(text.unknownResult.title);
    });

    it('keeps the requestId after a 503, and takes a new one for a new shipment', async () => {
      await fillAll();
      await submit();
      const first = await failWith503();
      expect(cashBox()!.checked).toBe(true);
      await submit();
      const second = await answerCreation(200);
      expect(second.cashReceived).toBe(76);
      expect(second.requestId).toBe(first.requestId);

      await page.click(en.agent.created.another);
      expect(page.value('id-number')).toBe('');
      expect(page.value('weight')).toBe('');
      expect(has('sender-phone')).toBe(false);

      await fillAll();
      await submit();
      expect((await answerCreation()).requestId).not.toBe(first.requestId);
    });

    async function failWith503(): Promise<NewShipment> {
      const request = page.request('POST', CREATE);
      request.flush(null, { status: 503, statusText: 'Error' });
      await page.settle();
      return request.request.body as NewShipment;
    }
  });

  describe('payment', () => {
    const payment = en.agent.payment;
    const NEW_QUOTE = { ...FAKE_QUOTE, price: { ...FAKE_QUOTE.price, total: 79 } };

    beforeEach(async () => {
      await open();
      await fillAll();
    });

    it('asks to confirm the total of the quote', () => {
      expect(page.element.textContent).toContain(payment.rule);
      expect(textOf(cashBox()!.closest('label')!)).toBe('I received 76 MAD in cash');
    });

    it('creates nothing without the tick, and moves the focus to it', async () => {
      cashBox()!.click();
      await submit();

      page.backend.expectNone(CREATE);
      expect(error('cash-received')).toBe(payment.missing);
      expect(document.activeElement).toBe(cashBox());
      expect(cashBox()!.getAttribute('aria-describedby')).toBe('cash-received-error');

      cashBox()!.click();
      await page.settle();
      expect(error('cash-received')).toBeUndefined();
    });

    it('shows the missing tick with the errors of the fields, and focuses the first field', async () => {
      cashBox()!.click();
      await page.fill({ 'recipient-name': '' });
      await submit();

      expect(error('cash-received')).toBe(payment.missing);
      expect(document.activeElement?.id).toBe('recipient-name');
    });

    it.each<[string, () => Promise<void>]>([
      ['weight', () => page.fill({ weight: '13' })],
      ['delivery mode', () => page.choose('HOME')],
    ])('removes the box, then the tick, when the %s changes', async (_name, change) => {
      await change();
      expect(cashBox()).toBeNull();

      await answerQuote();
      expect(cashBox()!.checked).toBe(false);
    });

    it('removes the box when the agency changes', async () => {
      await page.fill({ region: 'MS' });
      expect(cashBox()).toBeNull();
    });

    it('on a wrong amount, shows the new price and asks for a new tick', async () => {
      await submit();
      await page.fail('POST', CREATE, 409, { expectedAmount: 79 });

      expect(page.alert).toContain('The price is now 79 MAD.');
      expect(page.alert).toContain(payment.changed.text);
      expect(page.element.textContent).not.toContain(text.otherName.title);
      expect(panel()).not.toContain('76 MAD');
      expect(cashBox()).toBeNull();
      expect(submitButton().disabled).toBe(true);

      (await waitForQuote()).flush(NEW_QUOTE);
      await page.settle();
      expect(page.alert).toContain('The price is now 79 MAD.');
      expect(cashBox()!.checked).toBe(false);
      for (const [id, value] of [
        ['id-number', 'CL200001'],
        ['sender-phone', OMAR.phone],
        ['recipient-phone', '0611111111'],
        ['agency', MAARIF.id],
        ['weight', '12'],
      ]) {
        expect(page.value(id)).toBe(value);
      }
      await submit();
      page.backend.expectNone(CREATE);

      cashBox()!.click();
      await submit();
      expect((await answerCreation()).cashReceived).toBe(79);
    });

    it('forgets the message about the price when another one is asked', async () => {
      await submit();
      await page.fail('POST', CREATE, 409, { expectedAmount: 79 });
      await page.fill({ weight: '13' });

      expect(page.alert).toBeUndefined();
      await answerQuote();
    });

    it('keeps the price and the tick on another 409', async () => {
      await submit();
      await page.fail('POST', CREATE, 409);

      expect(page.alert).toContain(text.otherName.title);
      expect(cashBox()!.checked).toBe(true);
      await waitForNoQuote();
    });
  });

  describe('result', () => {
    beforeEach(async () => {
      await open();
      await fillAll();
      await submit();
    });

    const created = () => page.element.querySelector('app-shipment-created')!;

    it('shows the values of the answer, not of the form', async () => {
      await answerCreation(201, fakeShipment('RECEIVED_AT_AGENCY', { senderName: 'Other Name' }));

      for (const value of [
        FAKE_NUMBER,
        en.statuses.RECEIVED_AT_AGENCY,
        'Other Name',
        'Hind Recipient',
        '+212600000003',
        'Maârif, Casablanca',
        en.deliveryModes.HOME.label,
        '12 kg',
        '76 MAD',
        'Monday, 28 December 2026',
      ]) {
        expect(created().textContent).toContain(value);
      }
      expect(created().textContent).not.toContain(en.agent.created.alreadyRegistered.title);
      expect(created().querySelector('a')?.getAttribute('href')).toBe(
        `/agent/shipments/${FAKE_NUMBER}`,
      );
    });

    it('says that it was paid, and leads to the cash of the day', async () => {
      await answerCreation();

      expect(created().textContent).toContain('76 MAD paid in cash');
      const link = [...created().querySelectorAll('a')].find(
        (candidate) => textOf(candidate) === en.agent.created.cash,
      );
      expect(link?.getAttribute('href')).toBe('/agent/cash');
    });

    it('on a 200, says that the shipment was already registered', async () => {
      await answerCreation(200);

      expect(created().textContent).toContain(en.agent.created.alreadyRegistered.title);
      expect(created().textContent).toContain(en.agent.created.alreadyRegistered.text);
    });

    it('copies the number', async () => {
      const writeText = vi.fn().mockResolvedValue(undefined);
      vi.stubGlobal('navigator', { ...navigator, clipboard: { writeText } });
      await answerCreation();

      await page.click(en.agent.created.copy);

      expect(writeText).toHaveBeenCalledWith(FAKE_NUMBER);
      expect(created().textContent).toContain(en.agent.created.copied);
    });
  });
});
