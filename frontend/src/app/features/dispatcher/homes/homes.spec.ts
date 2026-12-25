import { Homes } from '../../../core/deliveries/homes.models';
import { fakeHome, fakeHomes } from '../../../core/deliveries/homes.testing';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { Driver } from '../../../core/staff/staff.models';
import { MOTORBIKE_DRIVER, TRUCK_DRIVER, VAN_DRIVER } from '../../../core/staff/staff.testing';
import { networkDay } from '../../../core/time/network-time';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { DRIVERS, HOMES, openDispatcherPage } from '../dispatcher-page.testing';

const texts = TRANSLATIONS.en;
const en = texts.dispatcher.homes;
const GIVE = `${HOMES}/give`;

const LATER = fakeHome('TF-1');
const TODAY = fakeHome('TF-2', { expectedDeliveryDate: networkDay() });
const LATE = fakeHome('TF-3', {
  expectedDeliveryDate: '2026-12-01',
  failedTries: 2,
  lastFailureReason: 'ABSENT',
});
const HEAVY = fakeHome('TF-4', { weightKg: 25 });
const WRONG_ADDRESS = fakeHome('TF-5', {
  failedTries: 1,
  lastFailureReason: 'WRONG_ADDRESS',
  addressToCorrect: true,
});
const GIVEN = fakeHome('TF-6', { driver: { id: 'moto-1', name: 'Mounir Moto' } });

describe('HomesPage', () => {
  let page: PageForTests;

  async function open(
    homes: Partial<Homes>,
    drivers: Driver[] = [MOTORBIKE_DRIVER, VAN_DRIVER, TRUCK_DRIVER],
  ): Promise<void> {
    page = await openDispatcherPage('/dispatcher/homes');
    await page.answer('GET', HOMES, fakeHomes(homes));
    await page.answer('GET', DRIVERS, drivers);
  }

  afterEach(() => page.backend.verify());

  const numbers = () => page.cells.map(([number]) => number?.split(' ')[0]);
  const option = (text: string) =>
    [...page.panel.querySelectorAll('option')].find((item) => textOf(item) === text)!;

  it('has three tabs with their number of parcels', async () => {
    await open({ toGive: [LATER, TODAY], given: [GIVEN] });

    expect(page.element.querySelector('h1')?.textContent).toContain('Home deliveries: Marrakech');
    const tabs = [...page.element.querySelectorAll('[role=tab]')].map(textOf);
    expect(tabs).toEqual(['To give 2 parcels', 'Given 1 parcel', 'Out for delivery 0 parcels']);
  });

  it('shows the late parcels first, with their failed tries', async () => {
    await open({ toGive: [LATER, TODAY, LATE] });

    expect(numbers()).toEqual(['TF-3', 'TF-2', 'TF-1']);
    expect(page.cells[0]).toEqual([
      'TF-3 3 kg',
      'Hind Recipient+21260000000312 rue des Tests',
      'Late: 1 December2 failed triesNobody at home',
    ]);
    expect(page.cells.slice(1).map((row) => row[2])).toEqual([
      'Expected today',
      'Expected 28 December',
    ]);
  });

  it('gives parcels to a driver', async () => {
    await open({ toGive: [LATER, TODAY] });
    await page.click(en.giveNone);
    expect(page.alert).toBe(en.tickOne);
    page.backend.expectNone({ method: 'POST' });

    await page.tick(texts.parcels.tickAll);
    expect(textOf(page.panel.querySelector('dl')!)).toBe('Number of parcels2Heaviest parcel 3 kg');
    // An intercity driver never delivers at home.
    expect(page.options('driver-to-give')).toEqual([
      texts.dispatcher.driver.choose,
      'Mounir Moto (Motorbike)',
      'Vera Van (Van)',
    ]);
    await page.fill({ 'driver-to-give': 'moto-1' });
    await page.click('Give 2 parcels');
    const request = await page.answer('POST', GIVE, null);
    expect(request.request.body).toEqual({
      driverId: 'moto-1',
      trackingNumbers: ['TF-1', 'TF-2'],
    });
    await page.answer('GET', HOMES, fakeHomes({ given: [GIVEN] }));

    expect(page.success).toBe('You gave 2 parcels to Mounir Moto.');
    expect(document.activeElement?.textContent).toContain('You gave 2 parcels');
    expect(page.panel.textContent).toContain(en.toGive.empty);
  });

  it('changes the driver of a given parcel', async () => {
    await open({ given: [GIVEN] });
    await page.openTab(en.given.tab);
    expect(page.panel.textContent).toContain('possible until the driver takes the parcel');
    expect(page.cells[0].at(-1)).toBe('Mounir Moto');

    await page.tick('Tick TF-6');
    await page.fill({ 'driver-given': 'van-1' });
    await page.click('Give 1 parcel');
    const request = await page.answer('POST', GIVE, null);
    expect(request.request.body).toEqual({ driverId: 'van-1', trackingNumbers: ['TF-6'] });
    const moved = { ...GIVEN, driver: { id: 'van-1', name: 'Vera Van' } };
    await page.answer('GET', HOMES, fakeHomes({ given: [moved] }));

    expect(page.success).toBe('You gave 1 parcel to Vera Van.');
    expect(page.cells[0].at(-1)).toBe('Vera Van');
    expect(page.box('Tick TF-6').checked).toBe(false);
  });

  it('only shows the parcels that are out for delivery', async () => {
    await open({ out: [GIVEN] });
    await page.openTab(en.out.tab);

    expect(page.cells[0].at(-1)).toBe('Mounir Moto');
    expect(page.panel.querySelector('input, select, button')).toBeNull();
  });

  describe('a parcel that is too heavy', () => {
    it('blocks the motorbike drivers and explains it', async () => {
      await open({ toGive: [LATER, HEAVY] });
      expect(option('Mounir Moto (Motorbike)').disabled).toBe(false);

      await page.tick('Tick TF-4');
      expect(option('Mounir Moto (Motorbike)').disabled).toBe(true);
      expect(option('Vera Van (Van)').disabled).toBe(false);
      expect(page.panel.querySelector('form [role=status]')?.textContent).toContain(
        'a motorbike carries parcels up to 20 kg, and the heaviest one is 25 kg',
      );
    });

    it('blocks the van drivers above 100 kg', async () => {
      await open({ toGive: [{ ...HEAVY, weightKg: 100.5 }] });
      await page.tick('Tick TF-4');

      expect(option('Vera Van (Van)').disabled).toBe(true);
      expect(page.panel.textContent).toContain('a van carries parcels up to 100 kg');
    });

    it('refuses the driver chosen before the heavy parcel', async () => {
      await open({ toGive: [LATER, HEAVY] });
      await page.tick('Tick TF-1');
      await page.fill({ 'driver-to-give': 'moto-1' });
      await page.tick('Tick TF-4');
      await page.click('Give 2 parcels');

      page.backend.expectNone({ method: 'POST' });
      expect(page.panel.textContent).toContain(texts.validation.tooHeavyForDriver);
      await page.tick('Tick TF-4');
      await page.click('Give 1 parcel');
      page.request('POST', GIVE);
    });
  });

  describe('an address to correct', () => {
    const ADDRESS = `${HOMES}/TF-5/address`;
    const OPEN = 'Correct the address of TF-5';

    it('cannot be given, even with "tick all"', async () => {
      await open({ toGive: [LATER, WRONG_ADDRESS] });
      expect(() => page.box('Tick TF-5')).toThrow();
      expect(page.panel.textContent).toContain(en.address.toCorrect);

      await page.tick(texts.parcels.tickAll);
      expect(page.buttons('Give 1 parcel').length).toBe(1);
    });

    it('is corrected, then the parcel can be given', async () => {
      await open({ toGive: [WRONG_ADDRESS] });
      await page.click(OPEN);
      for (const text of ['+212600000003', '12 rue des Tests', 'the same city: Marrakech']) {
        expect(page.dialog?.textContent).toContain(text);
      }
      await page.click(en.address.save, page.dialog!);
      page.backend.expectNone({ method: 'PUT' });
      expect(page.dialog?.textContent).toContain(texts.validation.required);

      await page.fill({ 'new-street': ' 27 rue Neuve ' });
      await page.click(en.address.save, page.dialog!);
      const request = await page.answer('PUT', ADDRESS, null);
      expect(request.request.body).toEqual({ streetAddress: '27 rue Neuve' });
      const corrected = { ...WRONG_ADDRESS, streetAddress: '27 rue Neuve' };
      await page.answer(
        'GET',
        HOMES,
        fakeHomes({ toGive: [{ ...corrected, addressToCorrect: false }] }),
      );

      expect(page.dialog).toBeNull();
      expect(page.success).toContain('The address of TF-5 is corrected');
      expect(page.buttons(OPEN)).toEqual([]);
      expect(page.box('Tick TF-5')).toBeTruthy();
    });

    it('keeps the new street when the service is unavailable', async () => {
      await open({ toGive: [WRONG_ADDRESS] });
      await page.click(OPEN);
      await page.fill({ 'new-street': '27 rue Neuve' });
      await page.click(en.address.save, page.dialog!);
      await page.fail('PUT', ADDRESS, 503);

      expect(page.dialog?.textContent).toContain(texts.apiErrors.unavailable.title);
      expect(page.value('new-street')).toBe('27 rue Neuve');
    });

    it('offers to reload when someone corrected it before', async () => {
      await open({ toGive: [WRONG_ADDRESS] });
      await page.click(OPEN);
      await page.fill({ 'new-street': '27 rue Neuve' });
      await page.click(en.address.save, page.dialog!);
      await page.fail('PUT', ADDRESS, 409);
      expect(page.dialog?.textContent).toContain(en.address.gone.title);

      await page.click(texts.parcels.reload, page.dialog!);
      await page.answer('GET', HOMES, fakeHomes({ toGive: [LATER] }));
      expect(page.dialog).toBeNull();
    });
  });

  it('names the refused parcels, keeps the choices and offers to reload', async () => {
    await open({ toGive: [LATER, TODAY] });
    await page.tick(texts.parcels.tickAll);
    await page.fill({ 'driver-to-give': 'van-1' });
    await page.click('Give 2 parcels');
    await page.fail('POST', GIVE, 409, { trackingNumbers: ['TF-2'] });

    expect(page.alert).toContain(texts.parcels.refused.title);
    expect(page.alert).toContain('TF-2');
    expect(page.box('Tick TF-1').checked).toBe(true);
    expect(page.value('driver-to-give')).toBe('van-1');
    await page.click(texts.parcels.reload, page.panel);
    await page.answer('GET', HOMES, fakeHomes({ toGive: [LATER] }));
    expect(page.alert).toBeUndefined();
  });

  it('explains that the city has no driver for the homes', async () => {
    await open({ toGive: [LATER] }, [TRUCK_DRIVER]);

    expect(page.panel.textContent).toContain(texts.dispatcher.driver.none.title);
    expect(page.buttons(en.giveNone)).toEqual([]);
  });
});
