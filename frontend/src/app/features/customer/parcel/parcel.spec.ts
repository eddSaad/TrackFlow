import { CITIES_URL } from '../../../core/network/network-api';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES } from '../../../core/network/network.testing';
import { CustomerEvent, CustomerShipment } from '../../../core/shipments/customer-shipment.models';
import {
  fakeCustomerShipment,
  fakeHistory,
} from '../../../core/shipments/customer-shipment.testing';
import { FAKE_NUMBER, REFUND, RETURN_FEE } from '../../../core/shipments/shipment.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { ParcelPage } from './parcel';

const API = `/v1/api/shipment/client/${FAKE_NUMBER}`;
const HISTORY = `/v1/api/tracking/customer/shipment-historique/${FAKE_NUMBER}`;
const texts = TRANSLATIONS.en.customer;

describe('ParcelPage', () => {
  let page: PageForTests;
  afterEach(() => page.backend.verify());

  async function open(): Promise<void> {
    page = await PageForTests.open(`/customer/shipments/${FAKE_NUMBER}`, [
      { path: 'customer/shipments/:trackingNumber', component: ParcelPage },
    ]);
    await page.answer('GET', CITIES_URL, FAKE_CITIES);
  }

  async function show(shipment: CustomerShipment, events: CustomerEvent[]): Promise<void> {
    await open();
    await page.answer('GET', API, shipment);
    await page.answer('GET', HISTORY, events);
  }

  const read = (selector: string) => {
    const element = page.element.querySelector(selector);
    return element ? textOf(element) : null;
  };

  it('shows the parcel, its steps, its history and its price', async () => {
    const events = fakeHistory('RECEIVED_AT_AGENCY', 'AT_ORIGIN_WAREHOUSE', 'IN_TRANSIT');
    await show(fakeCustomerShipment('IN_TRANSIT'), events);

    expect(read('app-parcel-band')).toBe(`${FAKE_NUMBER}On the roadExpected 28 December`);
    expect(read('app-parcel-steps [aria-current=step]')).toBe('On the road3 December');
    expect(read('app-parcel-steps')).toContain('Arrived in Casablanca');
    const history = [...page.element.querySelectorAll('.events__status')].map(textOf);
    expect(history).toEqual(['On the road', 'At origin warehouse', 'Received at agency']);
    const details = read('app-parcel-details');
    expect(details).toContain('Guéliz, Marrakech');
    expect(details).toContain('Maârif, Casablanca');
    expect(details).toContain('12 rue des Tests');
    expect(details).toContain('12 kg');
    expect(details).toContain('76 MAD');
    expect(read('app-parcel-notice')).toBe('');
  });

  it('starts at the home of the sender when a driver collected the parcel', async () => {
    const [collected] = fakeHistory('CREATED');
    const events = [{ ...collected, placeType: 'HOME' as const, place: null }];
    const shipment = fakeCustomerShipment('CREATED');
    await show({ ...shipment, price: { ...shipment.price, homeCollection: 20 } }, events);

    expect(read('app-parcel-steps [aria-current=step]')).toBe('Collected at home1 December');
    expect(read('app-parcel-history')).toContain('At the sender’s home, Marrakech');
    expect(read('app-parcel-details')).toContain('Home collection20 MAD');
  });

  it('explains a failed delivery', async () => {
    const events = fakeHistory('OUT_FOR_DELIVERY', ['DELIVERY_FAILED', 'ABSENT']);
    await show(fakeCustomerShipment('DELIVERY_FAILED'), events);

    const notice = read('app-parcel-notice');
    expect(notice).toContain('New try on 28 December');
    expect(notice).toContain('Reason: Nobody at home');
    expect(notice).toContain(
      'After 3 tries, the parcel waits 15 days at the agency Maârif, Casablanca.',
    );
  });

  it('says that the recipient will collect the parcel at the agency', async () => {
    await show(fakeCustomerShipment('AT_DESTINATION_WAREHOUSE', { goesToAgency: true }), []);

    expect(read('app-parcel-notice')).toContain('at the agency Maârif, Casablanca');
  });

  it('says what to pay for a return', async () => {
    const events = fakeHistory('RETURNING', 'RETURNED');
    await show(fakeCustomerShipment('RETURNED', { settlement: RETURN_FEE }), events);

    expect(read('app-parcel-band')).toContain('Ready to take backTo pay for the return 35 MAD');
    const notice = read('app-parcel-notice');
    expect(notice).toContain('at the agency Guéliz, Marrakech');
    expect(notice).toContain('35 MAD in cash');
    expect(notice).toContain(texts.takeBack.untilPaid);
  });

  it('separates a shipment canceled at the agency from one canceled at the warehouse', async () => {
    const canceled = fakeCustomerShipment('CANCELED', { settlement: REFUND });
    await show(canceled, fakeHistory('RECEIVED_AT_AGENCY', 'CANCELED'));
    const notice = read('app-parcel-notice');
    expect(notice).toContain('You get 27 MAD back');
    expect(notice).not.toContain(texts.takeBack.untilPaid);
  });

  it('says that a shipment canceled at the warehouse first comes back', async () => {
    const canceled = fakeCustomerShipment('CANCELED', { settlement: REFUND });
    await show(canceled, fakeHistory('RECEIVED_AT_AGENCY', 'AT_ORIGIN_WAREHOUSE', 'CANCELED'));

    expect(read('app-parcel-notice')).toContain(
      'The parcel first goes to the agency Guéliz, Marrakech.',
    );
  });

  it.each([
    [REFUND, 'You got 27 MAD back on 20 December'],
    [RETURN_FEE, 'You paid 35 MAD for the return on 20 December'],
  ])('shows what was settled when the parcel was taken back: %o', async (settlement, text) => {
    const givenBackAt = '2026-12-20T10:00:00Z';
    await show(fakeCustomerShipment('RETURNED', { settlement, givenBackAt }), []);

    expect(read('app-parcel-details')).toContain(text);
    expect(read('app-parcel-band')).toContain('Taken back');
    expect(read('app-parcel-notice')).toBe('');
  });

  it('shows the parcel while its history has not arrived', async () => {
    await open();
    await page.answer('GET', API, fakeCustomerShipment('RECEIVED_AT_AGENCY'));
    await page.fail('GET', HISTORY, 404);
    expect(read('app-parcel-history')).toContain(texts.history.empty);
    expect(page.alert).toBeUndefined();

    await page.click(TRANSLATIONS.en.parcels.reload);
    await page.answer('GET', HISTORY, fakeHistory('RECEIVED_AT_AGENCY'));
    expect(read('.events__status')).toBe('Received at agency');
  });

  it('shows the parcel, with an error only for the history', async () => {
    await open();
    await page.answer('GET', API, fakeCustomerShipment('OUT_FOR_DELIVERY'));
    await page.fail('GET', HISTORY, 503);

    expect(read('app-parcel-band')).toContain('Out for delivery');
    expect(read('app-parcel-details')).toContain('76 MAD');
    expect(page.element.querySelectorAll('[role=alert]')).toHaveLength(1);
    expect(read('app-parcel-history [role=alert]')).toContain(texts.history.failed.title);

    await page.click(TRANSLATIONS.en.parcels.retry);
    await page.answer('GET', HISTORY, fakeHistory('RECEIVED_AT_AGENCY'));
    expect(page.alert).toBeUndefined();
  });

  it('says that an unknown parcel was not found, with a link to the list', async () => {
    await open();
    await page.fail('GET', API, 404);
    await page.fail('GET', HISTORY, 404);

    expect(page.alert).toContain(texts.parcel.notFound.title);
    expect(page.element.querySelector('[role=alert] a')?.getAttribute('href')).toBe(
      '/customer/shipments',
    );
  });

  it('can try again when the parcel is unavailable', async () => {
    await open();
    await page.answer('GET', HISTORY, []);
    await page.fail('GET', API, 503);
    expect(page.alert).toContain(texts.parcel.unavailable.title);

    await page.click(texts.shipments.retry);
    await page.answer('GET', API, fakeCustomerShipment('DELIVERED'));
    expect(read('app-parcel-band')).toContain('Delivered');
  });
});
