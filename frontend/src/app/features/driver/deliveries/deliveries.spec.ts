import { DriverDeliveries } from '../../../core/deliveries/driver.models';
import {
  fakeDeliveries,
  fakeFailed,
  fakeToDeliver,
  fakeToTake,
} from '../../../core/deliveries/driver.testing';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { DELIVERIES, openDriverPage, readingOf } from '../driver-page.testing';

const texts = TRANSLATIONS.en;
const en = texts.driver.deliveries;
const TO_TAKE = fakeDeliveries({ toTake: [fakeToTake('TF-1'), fakeToTake('TF-2')] });

describe('DeliveriesPage', () => {
  let page: PageForTests;

  async function open(lists: DriverDeliveries): Promise<void> {
    page = await openDriverPage('/driver/deliveries', 'MOTORBIKE');
    await page.answer('GET', DELIVERIES, lists);
  }

  const items = () => [...page.panel.querySelectorAll('li')].map(readingOf);
  const selected = () => page.element.querySelector('[aria-selected=true] .tab__text');

  afterEach(() => page.backend.verify());

  it('has three tabs with their number of parcels, and opens the one to deliver', async () => {
    await open({
      ...TO_TAKE,
      toDeliver: [fakeToDeliver('TF-3')],
      toBringBack: [fakeFailed('TF-4')],
    });

    expect([...page.element.querySelectorAll('[role=tab]')].map(textOf)).toEqual([
      'To take 2 parcels',
      'To deliver 1 parcel',
      'To bring back 1 parcel',
    ]);
    expect(textOf(selected()!)).toBe(en.toDeliver.tab);
  });

  it('takes the ticked parcels', async () => {
    await open(TO_TAKE);
    expect(items()).toEqual(['TF-1 12 rue des Tests 3 kg', 'TF-2 12 rue des Tests 3 kg']);

    await page.click(en.toTake.actionNone);
    expect(page.alert).toBe(en.toTake.tickOne);

    await page.tick('Tick TF-1, 12 rue des Tests', 'Tick TF-2, 12 rue des Tests');
    await page.click('I have 2 parcels');
    const { request } = await page.answer('POST', `${DELIVERIES}/take`, null);
    expect(request.body).toEqual({ trackingNumbers: ['TF-1', 'TF-2'] });
    await page.answer('GET', DELIVERIES, fakeDeliveries({ toDeliver: [fakeToDeliver('TF-1')] }));

    expect(page.success).toBe('You have 2 parcels more to deliver.');
    expect(document.activeElement?.contains(page.element.querySelector('.message'))).toBe(true);
    expect(page.panel.textContent).toContain(en.toTake.empty);
  });

  it('names the refused parcels, and reloads', async () => {
    await open(TO_TAKE);
    await page.tick(texts.parcels.tickAll);
    await page.click('I have 2 parcels');
    await page.fail('POST', `${DELIVERIES}/take`, 409, { trackingNumbers: ['TF-2'] });

    expect(page.alert).toContain(texts.parcels.refused.title);
    expect(page.alert).toContain('TF-2');
    await page.click(texts.parcels.reload, page.panel);
    await page.answer('GET', DELIVERIES, fakeDeliveries({ toTake: [fakeToTake('TF-1')] }));
    expect(page.alert).toBeUndefined();
    expect(page.buttons('I have 1 parcel').length).toBe(1);
  });

  it.each([0, 503])('keeps the ticks when there is no answer (%i)', async (status) => {
    await open(TO_TAKE);
    await page.tick('Tick TF-1, 12 rue des Tests');
    await page.click('I have 1 parcel');
    if (status) {
      await page.fail('POST', `${DELIVERIES}/take`, status);
    } else {
      page.request('POST', `${DELIVERIES}/take`).error(new ProgressEvent('error'));
      await page.settle();
    }

    expect(page.alert).toContain(texts.driver.noAnswer.change.text);
    await page.click('I have 1 parcel');
    await page.answer('POST', `${DELIVERIES}/take`, null);
    await page.answer('GET', DELIVERIES, fakeDeliveries());
  });

  it('shows the parcels to deliver, with a link to each one', async () => {
    await open(
      fakeDeliveries({
        toDeliver: [1, 2, 3].map((tryNumber) => fakeToDeliver(`TF-${tryNumber}`, { tryNumber })),
      }),
    );

    const parcel = '12 rue des Tests Hind Recipient 3 kg';
    expect(items()).toEqual([
      `${parcel} 1st try`,
      `${parcel} 2nd try`,
      `${parcel} 3rd and last try`,
    ]);
    expect(page.panel.querySelector('a')?.getAttribute('href')).toBe('/driver/deliveries/TF-1');
  });

  it('says where each parcel to bring back goes next', async () => {
    await open(
      fakeDeliveries({
        toBringBack: [
          fakeFailed('TF-1'),
          fakeFailed('TF-2', { reason: 'PREFERS_AGENCY', next: 'AGENCY' }),
          fakeFailed('TF-3', { reason: 'REFUSED', next: 'SENDER' }),
        ],
      }),
    );

    expect(textOf(selected()!)).toBe(en.toBringBack.tab);
    expect(page.panel.textContent).toContain(en.toBringBack.help);
    expect(items()).toEqual([
      `TF-1 ${texts.failureReasons.ABSENT} ${en.toBringBack.next.TRY_AGAIN}`,
      `TF-2 ${texts.failureReasons.PREFERS_AGENCY} ${en.toBringBack.next.AGENCY}`,
      `TF-3 ${texts.failureReasons.REFUSED} ${en.toBringBack.next.SENDER}`,
    ]);
  });

  it('keeps the lists when a reload has no answer', async () => {
    await open(TO_TAKE);
    await page.click(texts.parcels.reload);
    await page.fail('GET', DELIVERIES, 503);

    expect(page.alert).toContain(texts.driver.noAnswer.load.text);
    expect(items().length).toBe(2);
  });
});
