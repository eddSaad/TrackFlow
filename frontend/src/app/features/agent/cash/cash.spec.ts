import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { TestRequest } from '@angular/common/http/testing';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { SessionStore } from '../../../core/auth/session-store';
import { LanguageService } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES, GUELIZ } from '../../../core/network/network.testing';
import { CashDay } from '../../../core/payments/cash.models';
import { networkDay } from '../../../core/time/network-time';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { CashPage } from './cash';

const CASH = '/v1/api/payment/agent/day';
const TODAY = networkDay();
const { agent, parcels } = TRANSLATIONS.en;
const en = agent.cash;

const DAY: CashDay = {
  date: '2026-07-10',
  movements: [
    {
      occurredAt: '2026-07-10T21:19:10.305Z',
      trackingNumber: 'TF-3',
      type: 'REFUND',
      agentName: 'Sara Agent',
      amount: 46,
    },
    {
      occurredAt: '2026-07-10T10:05:00Z',
      trackingNumber: 'TF-2',
      type: 'RETURN_FEE',
      agentName: 'Nadia Agent',
      amount: 35.5,
    },
    {
      occurredAt: '2026-07-10T09:00:00Z',
      trackingNumber: 'TF-1',
      type: 'SHIPMENT_PAID',
      agentName: 'Sara Agent',
      amount: 76,
    },
  ],
  // Not the sums of the lines: the page must show the totals of the backend.
  received: 514,
  givenBack: 198,
  total: 316,
};
const EMPTY: CashDay = { date: TODAY, movements: [], received: 0, givenBack: 0, total: 0 };

describe('CashPage', () => {
  let page: PageForTests;

  async function open(query = '', token = fakeToken({ agencyId: 'agency-1' })): Promise<void> {
    sessionStorage.setItem('trackflow.token', token);
    page = await PageForTests.open(`/agent/cash${query}`, [
      { path: 'agent/cash', component: CashPage },
      { path: 'agent/shipments/:trackingNumber', children: [] },
    ]);
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
    if (TestBed.inject(SessionStore).agencyId()) {
      await page.answer('GET', '/v1/api/network/agencies/agency-1', GUELIZ);
    }
  }

  afterEach(() => {
    page.backend.verify();
    sessionStorage.clear();
  });

  const query = ({ request }: TestRequest) => request.params.toString();
  const cells = () =>
    page.rows.map((row) => [...row.querySelectorAll('th, td')].map((cell) => textOf(cell)));
  const summary = () =>
    [...page.element.querySelectorAll('app-cash-summary :is(dt, dd)')].map((line) => textOf(line));
  const pressed = () =>
    [...page.element.querySelectorAll('[aria-pressed=true]')].map((button) => textOf(button));
  const url = () => TestBed.inject(Router).url;

  it('opens today, for all the agency', async () => {
    await open();
    expect(page.element.textContent).toContain(parcels.loading);
    expect(query(await page.answer('GET', CASH, EMPTY))).toBe('onlyMine=false');

    expect(page.element.querySelector('h1')?.textContent).toBe(
      'Cash of the day: Guéliz, Marrakech',
    );
    expect(page.value('cash-day')).toBe(TODAY);
    expect(pressed()).toEqual([en.allAgency]);
    expect(page.element.textContent).toContain(en.empty);
    expect(page.element.querySelector('table')).toBeNull();
    expect(page.element.textContent).toContain(en.rule);
    expect(page.element.textContent).toContain(en.delay);
  });

  it('shows the movements in the order of the backend, in the time of Morocco', async () => {
    await open('?date=2026-07-10');
    await page.answer('GET', CASH, DAY);

    expect(cells()).toEqual([
      ['22:19', 'TF-3', en.types.REFUND, 'Sara Agent', '-46 MAD given back'],
      ['11:05', 'TF-2', en.types.RETURN_FEE, 'Nadia Agent', '+35.5 MAD received'],
      ['10:00', 'TF-1', en.types.SHIPMENT_PAID, 'Sara Agent', '+76 MAD received'],
    ]);
    expect(page.element.querySelector('tbody a')?.getAttribute('href')).toBe(
      '/agent/shipments/TF-3',
    );
  });

  it('keeps the sign before the number in Arabic', async () => {
    await open('?date=2026-07-10');
    await page.answer('GET', CASH, DAY);
    TestBed.inject(LanguageService).use('ar');
    await page.settle();

    const amounts = [...page.element.querySelectorAll('.amount')].map(textOf);
    expect(amounts[0]).toMatch(/^\u200e-46 /);
    expect(amounts[2]).toMatch(/^\u200e\+76 /);
  });

  it('shows the totals of the backend, and what must be in the cash box', async () => {
    await open('?date=2026-07-10');
    await page.answer('GET', CASH, DAY);

    expect(summary()).toEqual([
      en.received,
      '514 MAD',
      en.givenBack,
      '198 MAD',
      en.inTheBox,
      '316 MAD',
    ]);
  });

  it('reads both filters in the URL', async () => {
    await open('?date=2026-07-10&onlyMine=true');
    expect(query(await page.answer('GET', CASH, DAY))).toBe('date=2026-07-10&onlyMine=true');

    expect(page.value('cash-day')).toBe('2026-07-10');
    expect(pressed()).toEqual([en.onlyMine]);
    expect(summary().slice(-2)).toEqual([en.myTotal, '316 MAD']);
  });

  it('puts both filters in the URL, and hides the old total while it loads', async () => {
    await open();
    await page.answer('GET', CASH, { ...DAY, date: TODAY });
    await page.fill({ 'cash-day': '2026-07-10' });
    expect(url()).toBe('/agent/cash?date=2026-07-10');
    expect(page.element.querySelector('app-cash-summary')).toBeNull();
    await page.answer('GET', CASH, DAY);

    await page.click(en.onlyMine);
    expect(url()).toBe('/agent/cash?date=2026-07-10&onlyMine=true');
    expect(query(await page.answer('GET', CASH, DAY))).toBe('date=2026-07-10&onlyMine=true');

    await page.click(en.allAgency);
    expect(url()).toBe('/agent/cash?date=2026-07-10');
    await page.answer('GET', CASH, DAY);
  });

  it('refuses a future day in the field', async () => {
    await open();
    await page.answer('GET', CASH, EMPTY);
    const field = page.element.querySelector<HTMLInputElement>('#cash-day')!;
    expect(field.max).toBe(TODAY);

    await page.fill({ 'cash-day': '2099-01-01' });

    expect(page.alert).toBe(en.dayRefused);
    expect(field.getAttribute('aria-describedby')).toBe('cash-day-error');
    expect(url()).toBe('/agent/cash');
    page.backend.expectNone(CASH);
  });

  it.each(['2099-01-01', 'yesterday', '2026-13-45'])(
    'opens today when the day of the URL is "%s"',
    async (date) => {
      await open(`?date=${date}`);

      expect(query(await page.answer('GET', CASH, EMPTY))).toBe('onlyMine=false');
      expect(page.value('cash-day')).toBe(TODAY);
    },
  );

  it('loads again, and keeps the table meanwhile', async () => {
    await open('?date=2026-07-10');
    await page.answer('GET', CASH, { ...DAY, movements: DAY.movements.slice(1) });
    await page.click(parcels.reload);
    expect(page.rows.length).toBe(2);

    await page.answer('GET', CASH, DAY);
    expect(page.rows.length).toBe(3);
  });

  it('says that the cash is unavailable, and can try again', async () => {
    await open();
    await page.fail('GET', CASH, 503);
    expect(page.alert).toContain(en.unavailable.title);
    expect(page.alert).toContain(en.unavailable.text);

    await page.click(parcels.retry);
    await page.answer('GET', CASH, EMPTY);
    expect(page.alert).toBeUndefined();
    expect(page.element.textContent).toContain(en.empty);
  });

  it('explains that the account has no agency', async () => {
    await open('', fakeToken());

    expect(page.element.textContent).toContain(agent.noAgency.title);
    expect(page.element.querySelector('#cash-day')).toBeNull();
    page.backend.expectNone(CASH);
  });
});
