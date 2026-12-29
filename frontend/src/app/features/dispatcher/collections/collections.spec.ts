import {
  fakeCollectedParcel,
  fakeDispatchCollections,
  fakeDispatchVisit,
  fakeReceipt,
} from '../../../core/collections/collections.testing';
import { DispatchCollections } from '../../../core/collections/dispatch-collection.models';
import { LANGUAGES } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { MOTORBIKE_DRIVER, TRUCK_DRIVER, VAN_DRIVER } from '../../../core/staff/staff.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { COLLECTIONS, DRIVERS, openDispatcherPage } from '../dispatcher-page.testing';

const texts = TRANSLATIONS.en;
const en = texts.dispatcher.collections;
const GIVE = `${COLLECTIONS}/give`;
const RECEIVE = `${COLLECTIONS}/receive`;

const LIGHT = fakeDispatchVisit('c1', { late: true, missedVisits: 1 });
const HEAVY = fakeDispatchVisit('c2', {
  sender: { name: 'Nora Heavy', phone: '+212600000009' },
  collectionAddress: '9 rue du Poids',
  moreThan20Kg: true,
});
const GIVEN = fakeDispatchVisit('c3', { driver: { id: 'moto-1', name: 'Mounir Moto' } });
const LIGHT_BOX = 'Tick the visit of Omar Client, 5 rue de la Collecte';
const HEAVY_BOX = 'Tick the visit of Nora Heavy, 9 rue du Poids';
const PARCELS = [
  fakeCollectedParcel('TF-1', { cash: 55.1 }),
  fakeCollectedParcel('TF-2', { cash: 84.2, weightKg: 12.5 }),
];

describe('CollectionsPage of the dispatcher', () => {
  let page: PageForTests;

  async function open(collections: Partial<DispatchCollections>): Promise<void> {
    page = await openDispatcherPage('/dispatcher/collections');
    await page.answer('GET', COLLECTIONS, fakeDispatchCollections(collections));
    await page.answer('GET', DRIVERS, [MOTORBIKE_DRIVER, VAN_DRIVER, TRUCK_DRIVER]);
  }

  async function openReceipts(receipts = [fakeReceipt(PARCELS)]): Promise<void> {
    await open({ toReceive: receipts });
    await page.openTab(en.toReceive.tab);
  }

  const reload = (collections: Partial<DispatchCollections> = {}) =>
    page.answer('GET', COLLECTIONS, fakeDispatchCollections(collections));
  const motorbike = () =>
    page.panel.querySelector<HTMLOptionElement>(`option[value="${MOTORBIKE_DRIVER.id}"]`)!;

  afterEach(() => page.backend.verify());

  it('counts the lines of each tab, and explains an empty one', async () => {
    await open({ toGive: [LIGHT, HEAVY], toReceive: [fakeReceipt(PARCELS)] });

    expect(page.element.querySelector('h1')?.textContent).toContain('Home collections: Marrakech');
    const tabs = [...page.element.querySelectorAll('[role=tab]')].map(textOf);
    expect(tabs[0]).toContain('2 visits');
    expect(tabs[1]).toContain('0 visits');
    expect(tabs[2]).toContain('2 parcels');
    await page.openTab(en.withDriver.tab);
    expect(page.panel.textContent).toContain(en.withDriver.empty);
  });

  it('shows the visits, with the late ones and the last tries', async () => {
    await open({ toGive: [LIGHT, HEAVY] });

    const [late, heavy] = page.cells;
    expect(late[0]).toBe('Omar Client+212600000002');
    expect(late[1]).toBe('5 rue de la Collecte Agency Guéliz Up to 20 kg');
    expect(late[2]).toContain('Morning, 9:00 to 13:00');
    expect(late[2]).toContain(texts.collections.late);
    expect(late[2]).toContain(en.lastVisit);
    expect(heavy[1]).toContain(texts.collections.weights.moreThan20);
    expect(heavy[2]).not.toContain(texts.collections.late);
    expect(heavy[2]).not.toContain(en.lastVisit);
  });

  it('gives the ticked visits to one driver, once', async () => {
    await open({ toGive: [LIGHT, HEAVY] });
    expect(page.options('driver-to-give')).toEqual([
      texts.dispatcher.driver.choose,
      'Mounir Moto (Motorbike)',
      'Vera Van (Van)',
    ]);
    await page.tick(LIGHT_BOX);
    await page.fill({ 'driver-to-give': MOTORBIKE_DRIVER.id });

    const [give] = page.buttons('Give 1 visit');
    give.click();
    give.click();
    await page.settle();
    const { request } = await page.answer('POST', GIVE, null);
    expect(request.body).toEqual({ driverId: 'moto-1', collectionIds: ['c1'] });
    await reload({ toGive: [HEAVY] });
    expect(page.success).toBe('You gave 1 visit to Mounir Moto.');
  });

  it('needs a visit and a driver', async () => {
    await open({ toGive: [LIGHT] });
    await page.click(en.giveNone);
    expect(page.panel.textContent).toContain(en.tickOne);
    expect(page.panel.textContent).toContain(texts.validation.required);
    expect(document.activeElement?.id).toBe('driver-to-give');
  });

  it('refuses a motorbike for more than 20 kg before sending', async () => {
    await open({ toGive: [LIGHT, HEAVY] });
    await page.tick(LIGHT_BOX);
    await page.fill({ 'driver-to-give': MOTORBIKE_DRIVER.id });
    expect(motorbike().disabled).toBe(false);

    await page.tick(HEAVY_BOX);
    expect(motorbike().disabled).toBe(true);
    expect(page.panel.textContent).toContain(en.tooHeavy);
    await page.click('Give 2 visits');
    expect(page.panel.textContent).toContain(texts.validation.tooHeavyForDriver);

    await page.fill({ 'driver-to-give': VAN_DRIVER.id });
    await page.click('Give 2 visits');
    const { request } = await page.answer('POST', GIVE, null);
    expect(request.body).toEqual({ driverId: 'van-1', collectionIds: ['c1', 'c2'] });
    await reload();
  });

  it('names the refused visits, and loads the lists again', async () => {
    await open({ toGive: [LIGHT, HEAVY] });
    await page.tick(LIGHT_BOX, HEAVY_BOX);
    await page.fill({ 'driver-to-give': VAN_DRIVER.id });
    await page.click('Give 2 visits');
    await page.fail('POST', GIVE, 409, { collectionIds: ['c2'] });
    await reload({ toGive: [LIGHT] });

    expect(page.alert).toContain(en.refused.title);
    expect(page.alert).toContain('Nora Heavy');
    expect(page.alert).not.toContain('Omar Client');
    expect(page.cells.length).toBe(1);
    expect(page.box(LIGHT_BOX).checked).toBe(true);
    expect(page.value('driver-to-give')).toBe(VAN_DRIVER.id);
  });

  it.each([
    [400, texts.dispatcher.driver.refused.title],
    [503, texts.apiErrors.unavailable.title],
  ])('keeps the ticks after a %i', async (status, title) => {
    await open({ toGive: [LIGHT] });
    await page.tick(LIGHT_BOX);
    await page.fill({ 'driver-to-give': VAN_DRIVER.id });
    await page.click('Give 1 visit');
    await page.fail('POST', GIVE, status);

    expect(page.alert).toContain(title);
    expect(page.box(LIGHT_BOX).checked).toBe(true);
  });

  it('changes the driver of a visit', async () => {
    await open({ withDriver: [GIVEN] });
    await page.openTab(en.withDriver.tab);
    expect(page.cells[0][3]).toBe('Mounir Moto');

    await page.tick(LIGHT_BOX);
    await page.fill({ 'driver-with-driver': VAN_DRIVER.id });
    await page.click('Give 1 visit', page.panel);
    const { request } = await page.answer('POST', GIVE, null);
    expect(request.body).toEqual({ driverId: 'van-1', collectionIds: ['c3'] });
    await reload();
  });

  it('receives the ticked parcels and their exact cash, once', async () => {
    await openReceipts();
    expect(page.panel.textContent).toContain(en.toReceive.help);
    expect(page.cells.map(([parcel, , cash]) => [parcel, cash])).toEqual([
      ['TF-1 3 kg', '55.1 MAD'],
      ['TF-2 12.5 kg', '84.2 MAD'],
    ]);
    expect(page.box('Tick TF-1').checked).toBe(true);
    expect(page.buttons('Confirm 2 parcels and 139.3 MAD').length).toBe(1);

    await page.tick('Tick TF-2');
    const [confirm] = page.buttons('Confirm 1 parcel and 55.1 MAD');
    confirm.click();
    confirm.click();
    await page.settle();
    const { request } = await page.answer('POST', RECEIVE, null);
    expect(request.body).toEqual({
      driverId: 'moto-1',
      trackingNumbers: ['TF-1'],
      cashReceived: 55.1,
    });
    await reload();
    expect(page.success).toBe('You received 1 parcel and 55.1 MAD from Mounir Moto.');
  });

  it('separates the drivers', async () => {
    const vera = { id: 'van-1', name: 'Vera Van' };
    await openReceipts([
      fakeReceipt([PARCELS[0]]),
      fakeReceipt([fakeCollectedParcel('TF-3', { cash: 100 })], vera),
    ]);

    expect([...page.panel.querySelectorAll('h2')].map(textOf)).toEqual(['Mounir Moto', 'Vera Van']);
    await page.click('Confirm 1 parcel and 100 MAD');
    const { request } = await page.answer('POST', RECEIVE, null);
    expect(request.body).toEqual({
      driverId: 'van-1',
      trackingNumbers: ['TF-3'],
      cashReceived: 100,
    });
    await reload();
  });

  it('confirms nothing without a tick', async () => {
    await openReceipts();
    await page.tick(texts.parcels.tickAll);
    await page.click(en.toReceive.confirmNone);

    expect(page.panel.textContent).toContain(en.toReceive.tickOne);
  });

  it('shows the right amount when the server expects another one', async () => {
    await openReceipts();
    await page.click('Confirm 2 parcels and 139.3 MAD');
    await page.fail('POST', RECEIVE, 409, { expectedAmount: 149.3 });
    // The old amount cannot be sent again while the list is loaded.
    expect(page.buttons('Confirm 2 parcels and 139.3 MAD')[0].disabled).toBe(true);
    await reload({
      toReceive: [fakeReceipt([PARCELS[0], fakeCollectedParcel('TF-2', { cash: 94.2 })])],
    });

    expect(page.alert).toContain('The right amount for Mounir Moto is 149.3 MAD.');
    expect(page.alert).toContain('Nothing was confirmed.');
    expect(page.success).toBe('');
    expect(page.buttons('Confirm 2 parcels and 149.3 MAD')[0].disabled).toBe(false);
  });

  it('shows the refused parcels, even when the driver has none left', async () => {
    await openReceipts();
    await page.click('Confirm 2 parcels and 139.3 MAD');
    await page.fail('POST', RECEIVE, 409, { trackingNumbers: ['TF-1', 'TF-2'] });
    await reload();

    expect(page.alert).toContain(en.toReceive.refused.title);
    expect(page.alert).toContain('TF-2');
    expect(page.panel.textContent).toContain(en.toReceive.empty);
  });

  it('keeps everything when there is no answer', async () => {
    await openReceipts();
    await page.tick('Tick TF-2');
    await page.click('Confirm 1 parcel and 55.1 MAD');
    await page.fail('POST', RECEIVE, 503);

    expect(page.alert).toContain(texts.apiErrors.unavailable.title);
    expect(page.box('Tick TF-2').checked).toBe(false);
  });

  it.each(LANGUAGES)('has all its texts in %s', async (language) => {
    await open({ toGive: [LIGHT, HEAVY], toReceive: [fakeReceipt(PARCELS)] });
    await page.use(language);
    page.panel.querySelectorAll('input')[2].click();
    await page.settle();

    expect(page.missingTexts).toEqual([]);
    expect(page.element.querySelector('.too-heavy')?.textContent).toBe(
      TRANSLATIONS[language].dispatcher.collections.tooHeavy,
    );
  });
});
