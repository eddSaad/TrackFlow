import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { HomeReturns } from '../../../core/deliveries/homes.models';
import { fakeReturned, fakeReturns } from '../../../core/deliveries/homes.testing';
import { networkDay } from '../../../core/time/network-time';
import { Arrival } from '../../../core/transports/transport.models';
import { fakeArrival, fakeArriving } from '../../../core/transports/transport.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { DISPATCH, openDispatcherPage, RETURNS } from '../dispatcher-page.testing';

const ARRIVALS = `${DISPATCH}/arrivals`;
const texts = TRANSLATIONS.en;
const en = texts.dispatcher.arrivals;

const PICKED_UP = fakeArriving('TF-1');
const ALSO_PICKED_UP = fakeArriving('TF-2', {
  nextStep: { type: 'HOME_DELIVERY', cityCode: 'MAR', agencyName: 'Guéliz' },
});
const LEFT = fakeArriving('TF-3', {
  direction: 'TO_AGENCY',
  nextStep: { type: 'ROUND', cityCode: 'MAR', agencyName: 'Guéliz' },
});
const ROUND = fakeArrival({
  scheduledAt: `${networkDay()}T12:00:00`,
  parcels: [PICKED_UP, ALSO_PICKED_UP, LEFT],
});
const TRIP = fakeArrival({
  id: 'trip-1',
  type: 'TRIP',
  scheduledAt: null,
  startCityCode: 'CAS',
  driver: { id: 'truck-1', name: 'Tarik Truck' },
  parcels: [
    fakeArriving('TF-9', {
      direction: 'TO_CITY',
      agencyName: null,
      nextStep: { type: 'ROUND', cityCode: 'MAR', agencyName: 'Guéliz' },
    }),
  ],
});

describe('ArrivalsPage', () => {
  let page: PageForTests;

  async function open(...arrivals: Arrival[]): Promise<void> {
    await openWithReturns([], ...arrivals);
  }

  async function openWithReturns(returns: HomeReturns[], ...arrivals: Arrival[]): Promise<void> {
    page = await openDispatcherPage('/dispatcher/arrivals');
    await answerLists(arrivals, returns);
  }

  async function answerLists(arrivals: Arrival[], returns: HomeReturns[] = []): Promise<void> {
    await page.answer('GET', ARRIVALS, arrivals);
    await page.answer('GET', RETURNS, returns);
  }

  afterEach(() => page.backend.verify());

  async function scan(number: string): Promise<HTMLInputElement> {
    const field = page.panel.querySelector<HTMLInputElement>('input[type=text]')!;
    field.focus();
    field.value = number;
    field.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
    await page.settle();
    return field;
  }

  it('has a tab for each round and each trip', async () => {
    await open(ROUND, TRIP);

    expect(page.element.querySelector('h1')?.textContent).toContain('Receive parcels: Marrakech');
    expect(page.tabs()).toEqual(['Round of 12:00 · 3 parcels', 'Trip from Casablanca · 1 parcel']);
    await page.openTab('Trip from');
    expect(page.panel.querySelector('h2')).toBeNull();
    expect(page.cells).toEqual([
      ['TF-9', 'Casablanca', '3 kg', 'Agency round, Guéliz', texts.parcels.withDriver],
    ]);
  });

  it('shows the day of a round of another day', async () => {
    await open(
      fakeArrival({ scheduledAt: '2026-12-24T12:00:00', state: 'BACK', parcels: [PICKED_UP] }),
    );

    expect(page.tabs()[0]).toBe('Round of 24 December 2026 at 12:00 · 1 parcel');
  });

  it('separates what was picked up from what was left at the agencies', async () => {
    await open(ROUND);

    const groups = [...page.panel.querySelectorAll('section')].map((group) => ({
      title: group.querySelector('h2')?.textContent,
      parcels: [...group.querySelectorAll('tbody th')].map(textOf),
    }));
    expect(groups).toEqual([
      { title: en.pickedUp.title, parcels: ['TF-1', 'TF-2'] },
      { title: en.left.title, parcels: ['TF-3'] },
    ]);
    expect(page.panel.textContent).toContain('Not ticked does not mean lost');
    expect(page.cells.map((row) => row[3])).toEqual([
      'Evening trip, Casablanca',
      'Home deliveries',
      'Agency round, Guéliz',
    ]);
  });

  it('ticks a scanned parcel, then waits for the next one', async () => {
    await open(ROUND);
    const field = await scan(' tf-1 ');

    expect(page.box('Tick TF-1').checked).toBe(true);
    expect(field.value).toBe('');
    expect(document.activeElement).toBe(field);
    expect(page.panel.querySelector('app-parcel-scan [role=status]')?.textContent).toContain(
      'TF-1 is ticked',
    );

    await page.tick('Tick TF-1');
    expect(page.panel.textContent).not.toContain('is ticked');

    await scan('TF-404');
    expect(page.alert).toContain('TF-404 is not in this list');
    expect(document.activeElement).toBe(field);

    await scan('TF-1');
    expect(page.alert).toBeUndefined();
    expect(page.box('Tick TF-1').checked).toBe(true);
  });

  it('confirms at once when everything is ticked', async () => {
    await open(ROUND);
    await page.tick(texts.parcels.tickAll);
    await page.click('Confirm 3 parcels');
    expect(page.dialog).toBeNull();
    const request = await page.answer('POST', `${ARRIVALS}/round-1`, null);
    expect(request.request.body).toEqual({ trackingNumbers: ['TF-1', 'TF-2', 'TF-3'] });
    await answerLists([]);

    expect(page.success).toBe('You confirmed 3 parcels. Vera Van is back.');
    expect(page.element.textContent).toContain(en.empty);
  });

  it('says what will be missing, with the two groups separated', async () => {
    await open(ROUND);
    await page.tick('Tick TF-1');
    await page.click('Confirm 1 parcel');
    page.backend.expectNone({ method: 'POST' });

    const groups = [...page.dialog!.querySelectorAll('.missing')].map(textOf);
    expect(groups.length).toBe(2);
    expect(groups[0]).toContain('Will become missing: 1 parcel');
    expect(groups[0]).toContain('TF-2');
    expect(groups[1]).toContain('Left at the agencies, not confirmed: 1 parcel');
    expect(groups[1]).toContain('TF-3');

    await page.click(en.dialog.action, page.dialog!);
    const request = await page.answer('POST', `${ARRIVALS}/round-1`, null);
    expect(request.request.body).toEqual({ trackingNumbers: ['TF-1'] });
    await answerLists([
      { ...ROUND, state: 'BACK', parcels: [{ ...ALSO_PICKED_UP, missing: true }] },
    ]);

    expect(page.dialog).toBeNull();
    expect(page.success).toBe('You confirmed 1 parcel. Vera Van is back.');
    expect(page.cells[0].at(-1)).toBe(texts.parcels.missing);
  });

  it('confirms an empty van', async () => {
    await open(fakeArrival());
    expect(page.panel.textContent).toContain(en.noParcel);
    expect(page.panel.querySelector('input')).toBeNull();
    await page.click(en.confirmEmpty);
    expect(page.dialog?.textContent).toContain(en.dialog.nothingExpected);
    await page.click(en.dialog.action, page.dialog!);
    const request = await page.answer('POST', `${ARRIVALS}/round-1`, null);
    expect(request.request.body).toEqual({ trackingNumbers: [] });
    await answerLists([]);

    expect(page.success).toBe('Vera Van is back without a parcel.');
  });

  it('needs a tick when the driver is already back', async () => {
    await open({ ...ROUND, state: 'BACK', parcels: [{ ...PICKED_UP, missing: true }, LEFT] });
    expect(page.panel.textContent).toContain('Vera Van is back. These parcels are still missing');
    await page.click(en.confirmNone);
    expect(page.alert).toBe(en.tickOne);
    expect(page.dialog).toBeNull();

    // The others are already missing: there is nothing to warn about.
    await page.tick('Tick TF-1');
    await page.click('Confirm 1 parcel');
    expect(page.dialog).toBeNull();
    await page.answer('POST', `${ARRIVALS}/round-1`, null);
    await answerLists([]);
  });

  it('names the refused parcels and keeps the ticks', async () => {
    await open(ROUND);
    await page.tick(texts.parcels.tickAll);
    await page.click('Confirm 3 parcels');
    await page.fail('POST', `${ARRIVALS}/round-1`, 409, { trackingNumbers: ['TF-3'] });

    expect(page.alert).toContain(texts.parcels.refused.title);
    expect(page.alert).toContain('TF-3');
    expect(page.box('Tick TF-1').checked).toBe(true);
    await page.click(texts.parcels.reload, page.panel);
    await answerLists([{ ...ROUND, parcels: [PICKED_UP, ALSO_PICKED_UP] }]);
    expect(page.alert).toBeUndefined();
  });

  describe('failed home deliveries', () => {
    const TO_TRY_AGAIN = fakeReturned('TF-5');
    const REFUSED = fakeReturned('TF-6', {
      weightKg: 7.5,
      reason: 'REFUSED',
      failedTries: 0,
      nextStep: { type: 'TRIP', cityCode: 'CAS', agencyName: 'Maârif' },
    });
    const BOTH = fakeReturns([TO_TRY_AGAIN, REFUSED]);
    const BODY = { driverId: 'moto-1', trackingNumbers: ['TF-5'] };

    it('has a tab for each driver, after the transports', async () => {
      await openWithReturns([BOTH], ROUND);

      expect(page.tabs()).toEqual(['Round of 12:00 · 3 parcels', 'Failed deliveries · 2 parcels']);
      await page.openTab(en.returns.tab);
      expect(page.cells).toEqual([
        ['TF-5', 'Nobody at home', '1', '3 kg', 'Home deliveries'],
        ['TF-6', 'Refuses the parcel', '0', '7.5 kg', 'Evening trip, Casablanca'],
      ]);
    });

    it('confirms a scanned parcel, and leaves the other one with its driver', async () => {
      await openWithReturns([BOTH]);
      expect(page.tabs()).toEqual(['Failed deliveries · 2 parcels']);
      expect(page.panel.textContent).toContain('they stay in this list, with Mounir Moto');

      await scan('tf-5');
      await page.click('Confirm 1 parcel');
      expect(page.dialog).toBeNull();
      const request = await page.answer('POST', RETURNS, null);
      expect(request.request.body).toEqual(BODY);
      await answerLists([], [fakeReturns([REFUSED])]);

      expect(page.success).toBe(
        'You confirmed 1 parcel from Mounir Moto. The others stay with Mounir Moto.',
      );
      expect(page.cells.map(([number]) => number)).toEqual(['TF-6']);
      expect(page.panel.textContent).not.toContain(texts.parcels.missing);
    });

    it('confirms everything', async () => {
      await openWithReturns([BOTH]);
      await page.tick(texts.parcels.tickAll);
      await page.click('Confirm 2 parcels');
      await page.answer('POST', RETURNS, null);
      await answerLists([]);

      expect(page.success).toBe('You confirmed 2 parcels from Mounir Moto.');
      expect(page.element.textContent).toContain(en.empty);
    });

    it('needs a tick', async () => {
      await openWithReturns([BOTH]);
      await page.click(en.confirmNone);

      expect(page.alert).toBe(en.tickOne);
      page.backend.expectNone({ method: 'POST' });
    });

    it('names the refused parcels and keeps the ticks', async () => {
      await openWithReturns([BOTH]);
      await page.tick('Tick TF-5');
      await page.click('Confirm 1 parcel');
      await page.fail('POST', RETURNS, 409, { trackingNumbers: ['TF-5'] });

      expect(page.alert).toContain(texts.parcels.refused.title);
      expect(page.alert).toContain('TF-5');
      expect(page.box('Tick TF-5').checked).toBe(true);
      await page.click(texts.parcels.reload, page.panel);
      await answerLists([], [fakeReturns([REFUSED])]);
      expect(page.alert).toBeUndefined();
    });
  });
});
