import { TestRequest } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { LANGUAGES } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { CLOSED_AGENCY, FAKE_CITIES, GUELIZ, MAARIF } from '../../../core/network/network.testing';
import {
  CashStatistics,
  CityNumbers,
  ParcelStatistics,
} from '../../../core/statistics/statistics.models';
import { addDays } from '../../../core/time/network-time';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { openAdminPage } from '../admin-page.testing';

const PARCELS = '/v1/api/shipment/admin/statistics';
const CASH = '/v1/api/payment/admin/statistics';
const CITIES = '/v1/api/network/cities';
const AGENCIES = '/v1/api/network/admin/agencies';
const { admin } = TRANSLATIONS.en;
const en = admin.statistics;
const TODAY = '2026-07-10';

const NOTHING = {
  newParcels: 0,
  delivered: 0,
  homeTries: 0,
  homeDeliveries: 0,
  averageDeliveryHours: null,
};
const CASABLANCA: CityNumbers = {
  cityCode: 'CAS',
  newParcels: 4,
  delivered: 9,
  homeTries: 10,
  homeDeliveries: 7,
  averageDeliveryHours: 49.5,
};
const MARRAKECH: CityNumbers = {
  cityCode: 'MAR',
  newParcels: 21,
  delivered: 2,
  homeTries: 2,
  homeDeliveries: 2,
  averageDeliveryHours: 45.6,
};

function parcelsOf(length: number, cities = [CASABLANCA, MARRAKECH]): ParcelStatistics {
  const sum = (key: 'newParcels' | 'delivered' | 'homeTries' | 'homeDeliveries') =>
    cities.reduce((total, city) => total + city[key], 0);
  const days = Array.from({ length }, (_, index) => ({
    day: addDays(TODAY, index + 1 - length),
    newParcels: 0,
  }));
  if (cities.length > 0) {
    days[length - 1].newParcels = 5;
    days[length - 3].newParcels = sum('newParcels') - 5;
  }
  return {
    total: {
      newParcels: sum('newParcels'),
      delivered: sum('delivered'),
      homeTries: sum('homeTries'),
      homeDeliveries: sum('homeDeliveries'),
      averageDeliveryHours: 48.8,
    },
    days,
    cities,
  };
}

function cashOf(...amounts: [agencyId: string, total: number][]): CashStatistics {
  const cents = amounts.reduce((sum, [, total]) => sum + Math.round(total * 100), 0);
  return {
    total: cents / 100,
    agencies: amounts.map(([agencyId, total]) => ({ agencyId, total })),
  };
}

const MONEY = cashOf([GUELIZ.id, 1500.1], [CLOSED_AGENCY.id, 200.2], [MAARIF.id, -41]);
const NO_MONEY = cashOf();

describe('StatisticsPage', () => {
  let page: PageForTests;

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date(`${TODAY}T10:00:00Z`) });
  });

  afterEach(() => {
    vi.useRealTimers();
    page.backend.verify();
  });

  /** The page with its cities and agencies, before the numbers. */
  async function open(query = ''): Promise<void> {
    page = await openAdminPage(`/admin/statistics${query}`);
    await page.answer('GET', CITIES, FAKE_CITIES);
    await page.answer('GET', AGENCIES, [GUELIZ, MAARIF, CLOSED_AGENCY]);
  }

  async function show(parcels = parcelsOf(7), cash = MONEY): Promise<void> {
    await page.answer('GET', PARCELS, parcels);
    await page.answer('GET', CASH, cash);
  }

  const query = ({ request }: TestRequest) => request.params.toString();
  const texts = (selector: string) => [...page.element.querySelectorAll(selector)].map(textOf);
  const numbers = () => texts('app-number-tile :is(.value, .failure)');
  const cities = () =>
    [...page.element.querySelectorAll('app-city-table tbody tr')].map((row) =>
      [...row.querySelectorAll('th, td')].map(textOf),
    );
  const bars = () => [...page.element.querySelectorAll<HTMLElement>('.bar')];
  const labels = () => bars().map((bar) => bar.getAttribute('aria-label'));
  const url = () => TestBed.inject(Router).url;

  it('opens the last 7 days, with the four numbers', async () => {
    await open();
    expect(numbers()).toEqual(['…', '…', '…', '…']);
    expect(query(await page.answer('GET', PARCELS, parcelsOf(7)))).toBe(
      'from=2026-07-04&to=2026-07-10',
    );
    expect(query(await page.answer('GET', CASH, MONEY))).toBe('from=2026-07-04&to=2026-07-10');

    expect(texts('[aria-pressed=true]')).toEqual(['7 days']);
    expect(page.element.textContent).toContain('From 4 July 2026 to 10 July 2026');
    expect(texts('.label')).toEqual([en.newParcels, en.delivered, en.success, en.cash]);
    expect(numbers()).toEqual(['25', '11', '75%', '1,659.3 MAD']);
  });

  it('shows 30 days, and keeps the choice in the URL', async () => {
    await open();
    await show();
    await page.click('30 days');

    expect(url()).toBe('/admin/statistics?days=30');
    const month = 'from=2026-06-11&to=2026-07-10';
    expect(query(await page.answer('GET', PARCELS, parcelsOf(30)))).toBe(month);
    expect(query(await page.answer('GET', CASH, MONEY))).toBe(month);
  });

  it('reads the period in the URL, and goes back to 7 days', async () => {
    await open('?days=30');
    expect(texts('[aria-pressed=true]')).toEqual(['30 days']);
    await show(parcelsOf(30));
    expect(bars().length).toBe(30);

    await page.click('7 days');
    expect(url()).toBe('/admin/statistics');
    await show();
    expect(bars().length).toBe(7);
  });

  it('opens 7 days when the period of the URL means nothing', async () => {
    await open('?days=12');
    expect(texts('[aria-pressed=true]')).toEqual(['7 days']);
    await show();
  });

  it.each([
    ['2026-07-10T22:59:00Z', 'from=2026-07-04&to=2026-07-10'],
    ['2026-07-10T23:01:00Z', 'from=2026-07-05&to=2026-07-11'],
  ])('at %s, today is the day in Morocco', async (now, expected) => {
    vi.setSystemTime(new Date(now));
    await open();

    expect(query(await page.answer('GET', PARCELS, parcelsOf(7)))).toBe(expected);
    expect(query(await page.answer('GET', CASH, MONEY))).toBe(expected);
  });

  describe('by city', () => {
    it('joins the parcels and the cash, also of a deactivated agency', async () => {
      await open();
      await show();

      expect(cities()).toEqual([
        ['Marrakech', '21', '2', '100%', '45.6 hours', '1,700.3 MAD'],
        ['Casablanca', '4', '9', `70% ${en.low} ${en.lowMeaning}`, '2.1 days', '-41 MAD'],
      ]);
      expect(page.element.textContent).toContain(en.rule);
    });

    it('shows a dash without any try or delivery', async () => {
      const newOnly = { ...NOTHING, cityCode: 'CAS', newParcels: 3 };
      await open();
      await show(parcelsOf(7, [newOnly]), NO_MONEY);

      expect(numbers()).toEqual(['3', '0', '-', '0 MAD']);
      expect(cities()).toEqual([['Casablanca', '3', '0', '-', '-', '0 MAD']]);
      expect(page.element.querySelector('app-badge')).toBeNull();
    });

    it.each([
      [398, '80%'],
      [397, `79% ${en.low} ${en.lowMeaning}`],
      [0, `0% ${en.low} ${en.lowMeaning}`],
    ])('with %s deliveries for 500 tries, shows %s', async (homeDeliveries, expected) => {
      await open();
      await show(parcelsOf(7, [{ ...CASABLANCA, homeTries: 500, homeDeliveries }]), NO_MONEY);

      expect(cities()[0][3]).toBe(expected);
    });

    it.each([
      [47.9, '47.9 hours'],
      [48, '2 days'],
      [1, '1 hour'],
    ])('writes an average of %s hours as %s', async (averageDeliveryHours, expected) => {
      await open();
      await show(parcelsOf(7, [{ ...CASABLANCA, averageDeliveryHours }]), NO_MONEY);

      expect(cities()[0][4]).toBe(expected);
    });

    it('puts the cash of unknown agencies in "Other", at the end', async () => {
      await open();
      await show(parcelsOf(7, [CASABLANCA]), cashOf(['x', 0.1], ['y', 0.2], [MAARIF.id, 10]));

      expect(cities().map(([city, , , , , cash]) => [city, cash])).toEqual([
        ['Casablanca', '10 MAD'],
        [en.other, '0.3 MAD'],
      ]);
      expect(numbers()[3]).toBe('10.3 MAD');
    });

    it('shows a city with cash but without parcels', async () => {
      await open();
      await show(parcelsOf(7, [CASABLANCA]), cashOf([GUELIZ.id, 35]));

      expect(cities()[1]).toEqual(['Marrakech', '0', '0', '-', '-', '35 MAD']);
    });

    it('sorts by name the cities with as many new parcels', async () => {
      const cityOf = (cityCode: string, newParcels: number) => ({
        ...NOTHING,
        cityCode,
        newParcels,
      });
      await open();
      await show(parcelsOf(7, [cityOf('SAF', 3), cityOf('MAR', 3), cityOf('CAS', 1)]), NO_MONEY);

      expect(cities().map(([city]) => city)).toEqual(['Marrakech', 'Safi', 'Casablanca']);
    });
  });

  describe('states', () => {
    it('keeps the parcels when the cash is not available, and tries again', async () => {
      await open();
      await page.answer('GET', PARCELS, parcelsOf(7));
      expect(cities()[0].at(-1)).toBe('…');
      await page.fail('GET', CASH, 503);

      expect(numbers().slice(0, 3)).toEqual(['25', '11', '75%']);
      expect(page.alert).toBe(en.cashUnavailable);
      expect(cities()[0]).toEqual(['Marrakech', '21', '2', '100%', '45.6 hours', en.notAvailable]);

      await page.click(admin.list.retry);
      page.backend.expectNone(PARCELS);
      await page.answer('GET', CASH, MONEY);
      expect(page.alert).toBeUndefined();
      expect(numbers()[3]).toBe('1,659.3 MAD');
    });

    it('keeps the cash when the parcels are not available, and tries again', async () => {
      await open();
      await page.answer('GET', CASH, MONEY);
      await page.fail('GET', PARCELS, 503);

      expect(numbers()).toEqual([en.notAvailable, en.notAvailable, en.notAvailable, '1,659.3 MAD']);
      expect(page.alert).toContain(en.parcelsUnavailable.title);
      expect(cities().map((cells) => [cells[0], cells[1], cells[5]])).toEqual([
        ['Casablanca', en.notAvailable, '-41 MAD'],
        ['Marrakech', en.notAvailable, '1,700.3 MAD'],
      ]);

      await page.click(admin.list.retry);
      page.backend.expectNone(CASH);
      await page.answer('GET', PARCELS, parcelsOf(7));
      expect(page.alert).toBeUndefined();
      expect(bars().length).toBe(7);
    });

    it('keeps the total of the cash when the agencies are not available', async () => {
      page = await openAdminPage('/admin/statistics');
      await page.answer('GET', CITIES, FAKE_CITIES);
      await page.fail('GET', AGENCIES, 503);
      await show();

      expect(numbers()[3]).toBe('1,659.3 MAD');
      expect(page.alert).toBe(en.agenciesUnavailable);
      expect(cities().map((cells) => cells[5])).toEqual([en.notAvailable, en.notAvailable]);

      await page.click(admin.list.retry);
      await page.answer('GET', AGENCIES, [GUELIZ, MAARIF, CLOSED_AGENCY]);
      expect(cities()[0][5]).toBe('1,700.3 MAD');
    });

    it('never shows the numbers of the old period under the new dates', async () => {
      await open();
      await show();
      await page.click('30 days');

      expect(page.element.textContent).toContain('From 11 June 2026 to 10 July 2026');
      expect(numbers()).toEqual(['…', '…', '…', '…']);
      expect(bars()).toEqual([]);
      expect(cities()).toEqual([]);
      expect(texts('[role=status]')).toEqual([admin.list.loading]);
      await show(parcelsOf(30));
      expect(texts('[role=status]')).toEqual(['']);
    });

    it('cancels the requests of the old period, so that a late answer changes nothing', async () => {
      await open();
      const late = [page.request('GET', PARCELS), page.request('GET', CASH)];
      await page.click('30 days');

      expect(late.map((request) => request.cancelled)).toEqual([true, true]);
      await show(parcelsOf(30), NO_MONEY);
      expect(bars().length).toBe(30);
      expect(numbers()[3]).toBe('0 MAD');
    });

    it('says that a period is empty instead of drawing it', async () => {
      await open();
      await show(parcelsOf(7, []), NO_MONEY);

      expect(numbers()).toEqual(['0', '0', '-', '0 MAD']);
      expect(page.element.querySelector('app-days-chart')?.textContent).toContain(en.noParcel);
      expect(page.element.querySelector('app-city-table')?.textContent).toContain(en.noCity);
      expect(page.element.querySelector('.chart, table')).toBeNull();
      expect(page.buttons(en.showNumbers)).toEqual([]);
    });
  });

  describe('chart', () => {
    it('writes the number and the date of each of the 7 days', async () => {
      await open();
      await show();

      expect(texts('.bar__number')).toEqual(['0', '0', '0', '0', '20', '0', '5']);
      expect(texts('.bar__date').at(-1)).toBe('10 Jul');
      expect(texts('.line__value')).toEqual(['8', '16', '24', '0']);
      expect(bars().every((bar) => !bar.hasAttribute('tabindex'))).toBe(true);
      expect(texts('.summary')).toEqual([
        '25 parcels in the period. Highest day: 8 July, with 20.',
      ]);
    });

    it('has the same numbers in its table', async () => {
      await open('?days=30');
      await show(parcelsOf(30));
      const drawn = labels();
      expect(drawn.slice(-3)).toEqual([
        '8 July: 20 parcels',
        '9 July: 0 parcels',
        '10 July: 5 parcels',
      ]);

      await page.click(en.showNumbers);
      expect(bars()).toEqual([]);
      const rows = [...page.element.querySelectorAll('app-days-chart tbody tr')].map((row) =>
        [...row.children].map(textOf).join(': '),
      );
      expect(rows.map((row) => `${row} parcels`)).toEqual(drawn);

      await page.click(en.showChart);
      expect(labels()).toEqual(drawn);
    });

    it('writes one date a week for 30 days, until today', async () => {
      await open('?days=30');
      await show(parcelsOf(30));

      expect(texts('.bar__date')).toEqual(['12 Jun', '19 Jun', '26 Jun', '3 Jul', '10 Jul']);
    });

    it.each([
      ['en', 'ArrowLeft', 'ArrowRight'],
      ['ar', 'ArrowRight', 'ArrowLeft'],
    ] as const)('goes from bar to bar with the arrows in "%s"', async (language, back, next) => {
      await open('?days=30');
      await show(parcelsOf(30));
      await page.use(language);
      const press = async (key: string) => {
        document.activeElement!.dispatchEvent(new KeyboardEvent('keydown', { key, bubbles: true }));
        await page.settle();
        return bars().indexOf(document.activeElement as HTMLElement);
      };
      expect(bars().filter((bar) => bar.tabIndex === 0)).toEqual([bars()[29]]);
      document.body.append(page.element);
      bars()[29].focus();

      expect(await press(next)).toBe(29);
      expect(await press(back)).toBe(28);
      expect(await press(next)).toBe(29);
      expect(await press('Home')).toBe(0);
      expect(bars().filter((bar) => bar.tabIndex === 0)).toEqual([bars()[0]]);
      expect(await press('End')).toBe(29);
    });
  });

  it.each(LANGUAGES)('has all its texts in "%s"', async (language) => {
    await open();
    await page.use(language);
    await page.fail('GET', CASH, 503);
    await page.answer('GET', PARCELS, parcelsOf(7));
    expect(page.missingTexts).toEqual([]);

    await page.click(TRANSLATIONS[language].admin.statistics.showNumbers);
    await page.click(TRANSLATIONS[language].admin.list.retry);
    await page.answer('GET', CASH, cashOf(['x', 5]));
    expect(page.missingTexts).toEqual([]);
    expect(page.element.textContent).toContain(TRANSLATIONS[language].admin.statistics.other);
  });
});
