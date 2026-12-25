import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { Driver } from '../../../core/staff/staff.models';
import { VAN_DRIVER } from '../../../core/staff/staff.testing';
import { Round } from '../../../core/transports/transport.models';
import { fakeRound } from '../../../core/transports/transport.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { DISPATCH, DRIVERS, openDispatcherPage } from '../dispatcher-page.testing';

const ROUNDS = `${DISPATCH}/rounds`;
const en = TRANSLATIONS.en.dispatcher;
const DRIVER = { id: 'van-1', name: 'Vera Van' };
const AGENCY = {
  agencyId: 'agency-1',
  agencyName: 'Guéliz',
  toBring: [
    { trackingNumber: 'TF-1', weightKg: 1.5, reason: 'DELIVERY' as const },
    { trackingNumber: 'TF-2', weightKg: 2, reason: 'RETURN' as const },
  ],
  toPickUp: [{ trackingNumber: 'TF-3', weightKg: 3, reason: 'CANCELED' as const }],
};
const BACK = fakeRound('09:00', { id: 'round-0', state: 'BACK', driver: DRIVER });
const ON_ROAD = fakeRound('10:30', {
  id: 'round-1',
  state: 'ON_ROAD',
  driver: DRIVER,
  agencies: [AGENCY],
});
const NEXT = fakeRound('12:00', { agencies: [AGENCY] });
const LATER = fakeRound('15:30');

describe('RoundsPage', () => {
  let page: PageForTests;

  async function open(rounds: Round[], drivers: Driver[] = [VAN_DRIVER]): Promise<void> {
    page = await openDispatcherPage('/dispatcher/rounds');
    await page.answer('GET', ROUNDS, rounds);
    const request = await page.answer('GET', DRIVERS, drivers);
    expect(request.request.params.get('type')).toBe('VAN');
  }

  afterEach(() => {
    vi.useRealTimers();
    page.backend.verify();
  });

  it('opens on the next round to prepare', async () => {
    await open([BACK, ON_ROAD, NEXT, LATER]);

    expect(page.element.querySelector('h1')?.textContent).toContain('Agency rounds: Marrakech');
    expect(page.tabs()).toEqual([
      '09:00 · back · 0 parcels',
      '10:30 · on the road · 3 parcels',
      '12:00 · to prepare · 3 parcels',
      '15:30 · to prepare · 0 parcels',
    ]);
    // The reason is only there when it is not a normal delivery.
    expect(page.cells).toEqual([['Guéliz', 'TF-1TF-2Return to the sender', 'TF-3Canceled']]);
    expect(textOf(page.panel.querySelector('dl')!)).toContain('6.5 kg');
  });

  it('explains that only the next round has parcels', async () => {
    await open([NEXT, LATER]);
    await page.openTab('15:30');

    expect(page.panel.textContent).toContain('are on the round of 12:00');
    expect(page.panel.querySelector('table')).toBeNull();
  });

  it('sends a round with a driver', async () => {
    await open([NEXT]);
    await page.click(en.rounds.send);
    page.backend.expectNone({ method: 'POST' });

    await page.fill({ 'driver-12:00': 'van-1' });
    await page.click(en.rounds.send);
    const started = { ...NEXT, id: 'round-2', state: 'ON_ROAD' as const, driver: DRIVER };
    const request = await page.answer('POST', ROUNDS, started);
    expect(request.request.body).toEqual({ time: '12:00', driverId: 'van-1' });
    await page.answer('GET', ROUNDS, [started]);

    expect(page.success).toBe('The round of 12:00 is on the road with Vera Van.');
    expect(page.buttons(en.rounds.send)).toEqual([]);
    expect(page.panel.querySelector('a')?.getAttribute('href')).toBe('/dispatcher/arrivals');
  });

  it('can send a round with nothing to bring', async () => {
    await open([fakeRound('12:00')]);

    expect(page.panel.textContent).toContain(en.rounds.empty);
    expect(page.buttons(en.rounds.send).length).toBe(1);
  });

  it('keeps the choice when the driver is already on the road', async () => {
    await open([NEXT]);
    await page.fill({ 'driver-12:00': 'van-1' });
    await page.click(en.rounds.send);
    await page.fail('POST', ROUNDS, 409);

    expect(page.alert).toContain(en.rounds.conflict.title);
    expect(page.alert).toContain('already on the road');
    expect(page.value('driver-12:00')).toBe('van-1');
  });

  it('explains that the city has no driver', async () => {
    await open([NEXT], []);

    expect(page.panel.textContent).toContain(en.driver.none.title);
    expect(page.panel.textContent).toContain('The administrator creates');
    expect(page.buttons(en.rounds.send)).toEqual([]);
  });

  it('can load the drivers again', async () => {
    page = await openDispatcherPage('/dispatcher/rounds');
    await page.answer('GET', ROUNDS, [NEXT]);
    await page.fail('GET', DRIVERS, 503);
    await page.click(en.driver.retry, page.panel);
    await page.answer('GET', DRIVERS, [VAN_DRIVER]);

    expect(page.options('driver-12:00')).toContain('Vera Van');
  });

  describe('extra round', () => {
    it('starts now, with the driver', async () => {
      vi.useFakeTimers({ now: new Date('2026-12-23T11:17:00Z'), toFake: ['Date'] });
      await open([NEXT]);
      await page.click(en.rounds.extra.open);
      expect(page.dialog?.textContent).toContain(en.rounds.extra.text);
      expect(page.value('extra-time')).toBe('11:17');

      await page.click(en.rounds.send, page.dialog!);
      page.backend.expectNone({ method: 'POST' });
      await page.fill({ 'extra-driver': 'van-1' });
      await page.click(en.rounds.send, page.dialog!);
      const started = { ...ON_ROAD, time: '11:17' };
      const request = await page.answer('POST', ROUNDS, started);
      expect(request.request.body).toEqual({ time: '11:17', driverId: 'van-1' });
      await page.answer('GET', ROUNDS, [started, NEXT]);

      expect(page.dialog).toBeNull();
      expect(page.success).toBe('The round of 11:17 is on the road with Vera Van.');
    });

    it('stays open with its choices after a refusal', async () => {
      await open([NEXT]);
      await page.click(en.rounds.extra.open);
      await page.fill({ 'extra-time': '13:15', 'extra-driver': 'van-1' });
      await page.click(en.rounds.send, page.dialog!);
      await page.fail('POST', ROUNDS, 409);

      expect(page.dialog?.textContent).toContain(en.rounds.conflict.title);
      expect(page.value('extra-time')).toBe('13:15');
      expect(page.value('extra-driver')).toBe('van-1');
    });

    it('is still there on Sunday, when there is no planned round', async () => {
      vi.useFakeTimers({ now: new Date('2026-12-27T11:17:00Z'), toFake: ['Date'] });
      await open([]);

      expect(page.element.textContent).toContain(en.rounds.sunday.title);
      expect(page.element.querySelector('[role=tab]')).toBeNull();
      expect(page.buttons(en.rounds.extra.open).length).toBe(1);
    });
  });
});
