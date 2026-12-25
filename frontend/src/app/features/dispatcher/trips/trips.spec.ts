import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { Driver } from '../../../core/staff/staff.models';
import { TRUCK_DRIVER } from '../../../core/staff/staff.testing';
import { Trips } from '../../../core/transports/transport.models';
import { fakeTrip, fakeTripParcel } from '../../../core/transports/transport.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { DISPATCH, DRIVERS, openDispatcherPage } from '../dispatcher-page.testing';

const TRIPS = `${DISPATCH}/trips`;
const texts = TRANSLATIONS.en;
const en = texts.dispatcher;
const PARCELS = [
  fakeTripParcel('TF-1', { weightKg: 1.5 }),
  fakeTripParcel('TF-2', { deliveryMode: 'HOME', reason: 'RETURN' }),
];
const WAITING: Trips = {
  destinations: [{ cityCode: 'CAS', distanceKm: 240, parcels: PARCELS }],
  trips: [],
};

describe('TripsPage', () => {
  let page: PageForTests;

  async function open(trips: Trips, drivers: Driver[] = [TRUCK_DRIVER]): Promise<void> {
    page = await openDispatcherPage('/dispatcher/trips');
    await page.answer('GET', TRIPS, trips);
    const request = await page.answer('GET', DRIVERS, drivers);
    expect(request.request.params.get('type')).toBe('INTERCITY');
  }

  afterEach(() => page.backend.verify());

  const facts = () => textOf(page.panel.querySelector('dl')!);

  it('shows the parcels of a city, all ticked', async () => {
    await open(WAITING);

    expect(page.element.querySelector('h1')?.textContent).toContain('Evening trips: Marrakech');
    expect(page.tabs()).toEqual(['Casablanca · 2 parcels']);
    expect(page.cells).toEqual([
      [
        'TF-1',
        `Maârif, Casablanca ${texts.deliveryModes.AGENCY.label}`,
        '1.5 kg',
        texts.parcels.reasons.DELIVERY,
      ],
      [
        'TF-2',
        `Maârif, Casablanca ${texts.deliveryModes.HOME.label}`,
        '3 kg',
        texts.parcels.reasons.RETURN,
      ],
    ]);
    expect(page.box('Tick TF-1').checked).toBe(true);
    expect(page.box('Tick TF-2').checked).toBe(true);
    expect(facts()).toContain('4.5 kg');
    expect(facts()).toContain('240 km');
  });

  it('starts a trip with the ticked parcels, the others stay', async () => {
    await open(WAITING);
    await page.tick('Tick TF-2');
    expect(facts()).toContain('1.5 kg');
    await page.click(en.trips.start);
    expect(page.dialog).toBeNull();
    expect(document.activeElement?.id).toBe('driver-CAS');

    await page.fill({ 'driver-CAS': 'truck-1' });
    await page.click(en.trips.start);
    const dialog = textOf(page.dialog!);
    expect(dialog).toContain('Start the trip to Casablanca?');
    expect(dialog).toContain('Tarik Truck');
    expect(dialog).toContain('1 parcel');
    expect(dialog).toContain(en.trips.dialog.text);
    page.backend.expectNone({ method: 'POST' });

    await page.click(en.trips.start, page.dialog!);
    const trip = fakeTrip({ parcels: [PARCELS[0]] });
    const request = await page.answer('POST', TRIPS, trip);
    expect(request.request.body).toEqual({
      destinationCityCode: 'CAS',
      driverId: 'truck-1',
      trackingNumbers: ['TF-1'],
    });
    await page.answer('GET', TRIPS, {
      destinations: [{ ...WAITING.destinations[0], parcels: [PARCELS[1]] }],
      trips: [trip],
    });

    expect(page.dialog).toBeNull();
    expect(page.success).toBe(
      'The trip to Casablanca is on the road with Tarik Truck and 1 parcel.',
    );
    expect(page.tabs()).toEqual(['Casablanca · 1 parcel', 'Casablanca · 1 parcel']);
    expect(page.cells.length).toBe(1);
    expect(page.cells[0][0]).toBe('TF-2');
    expect(page.box('Tick TF-2').checked).toBe(false);
  });

  it('needs at least one parcel', async () => {
    await open(WAITING);
    await page.tick(texts.parcels.tickAll);
    await page.fill({ 'driver-CAS': 'truck-1' });
    await page.click(en.trips.start);

    expect(page.alert).toBe(en.trips.tickOne);
    expect(page.dialog).toBeNull();
  });

  it('shows a started trip without anything to change', async () => {
    await open({ destinations: [], trips: [fakeTrip({ parcels: PARCELS })] });

    expect(page.element.textContent).toContain(en.trips.empty);
    expect(page.cells.length).toBe(2);
    expect(facts()).toContain('Tarik Truck');
    expect(page.panel.querySelector('input, button, select')).toBeNull();
  });

  it('keeps the choices when the driver is already on the road', async () => {
    await open(WAITING);
    await page.tick('Tick TF-2');
    await page.fill({ 'driver-CAS': 'truck-1' });
    await page.click(en.trips.start);
    await page.click(en.trips.start, page.dialog!);
    await page.fail('POST', TRIPS, 409);

    expect(page.dialog?.textContent).toContain(en.trips.conflict.title);
    await page.click(en.trips.dialog.back, page.dialog!);
    expect(page.value('driver-CAS')).toBe('truck-1');
    expect(page.box('Tick TF-1').checked).toBe(true);
    expect(page.box('Tick TF-2').checked).toBe(false);
  });

  it('names the refused parcels, then reloads', async () => {
    await open(WAITING);
    await page.fill({ 'driver-CAS': 'truck-1' });
    await page.click(en.trips.start);
    await page.click(en.trips.start, page.dialog!);
    await page.fail('POST', TRIPS, 409, { trackingNumbers: ['TF-1'] });
    expect(page.dialog?.textContent).toContain(texts.parcels.refused.title);
    expect(page.dialog?.textContent).toContain('TF-1');

    await page.click(texts.parcels.reload, page.dialog!);
    await page.answer('GET', TRIPS, {
      ...WAITING,
      destinations: [{ ...WAITING.destinations[0], parcels: [PARCELS[1]] }],
    });
    expect(page.dialog).toBeNull();
    expect(page.cells.length).toBe(1);
  });

  it('explains that the city has no intercity driver', async () => {
    await open(WAITING, []);

    expect(page.panel.textContent).toContain(en.driver.none.title);
    expect(page.buttons(en.trips.start)).toEqual([]);
  });
});
