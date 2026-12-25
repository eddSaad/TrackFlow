import { DriverTransport } from '../../../core/deliveries/driver.models';
import { fakeStop, fakeTransport } from '../../../core/deliveries/driver.testing';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES } from '../../../core/network/network.testing';
import { networkDay } from '../../../core/time/network-time';
import { Parcel } from '../../../core/transports/parcel.models';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { DRIVER, openDriverPage, readingOf } from '../driver-page.testing';

const texts = TRANSLATIONS.en;
const en = texts.driver;
const TRANSPORT = `${DRIVER}/transport`;

function parcel(trackingNumber: string, weightKg = 3): Parcel {
  return { trackingNumber, weightKg, reason: 'DELIVERY' };
}

describe('transport of the driver', () => {
  let page: PageForTests;

  const title = () => textOf(page.element.querySelector('h1')!);
  const cards = () => [...page.element.querySelectorAll('section')].map(readingOf);

  async function openRound(round: DriverTransport | null): Promise<void> {
    page = await openDriverPage('/driver/round', 'VAN');
    await page.answer('GET', TRANSPORT, round);
  }

  afterEach(() => page.backend.verify());

  it('shows the round, agency by agency', async () => {
    await openRound(
      fakeTransport({
        scheduledAt: `${networkDay()}T12:00:00`,
        agencies: [
          fakeStop({ toLeave: [parcel('TF-1')], left: [parcel('TF-2'), parcel('TF-3', 1.5)] }),
          fakeStop({
            agencyId: 'agency-3',
            agencyName: 'Daoudiate',
            toPickUp: [parcel('TF-4')],
            taken: [parcel('TF-5')],
          }),
        ],
      }),
    );

    expect(title()).toBe('Round of 12:00');
    expect(page.element.textContent).toContain(en.round.help);
    expect(cards()).toEqual([
      'Guéliz To leave: 1 parcel TF-1 3 kg Already left: 2 parcels TF-2 3 kg TF-3 1.5 kg',
      'Daoudiate To pick up: 1 parcel TF-4 3 kg Taken there: 1 parcel TF-5 3 kg',
    ]);
    expect(page.element.querySelector('main input')).toBeNull();
  });

  it('shows the trip', async () => {
    page = await openDriverPage('/driver/trip', 'INTERCITY');
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
    await page.answer(
      'GET',
      TRANSPORT,
      fakeTransport({
        type: 'TRIP',
        scheduledAt: null,
        destinationCityCode: 'CAS',
        parcels: [parcel('TF-1'), parcel('TF-2', 12)],
      }),
    );

    expect(title()).toBe('Trip to Casablanca');
    expect(page.element.textContent).toContain(en.trip.help);
    expect(cards()).toEqual(['2 parcels TF-1 3 kg TF-2 12 kg']);
  });

  it('explains that there is no transport, also after the round is confirmed', async () => {
    await openRound(fakeTransport({ agencies: [fakeStop({ left: [parcel('TF-1')] })] }));
    await page.click(texts.parcels.reload);
    await page.answer('GET', TRANSPORT, null);

    expect(title()).toBe(en.round.title);
    expect(page.element.textContent).toContain(en.noTransport.text);
    expect(cards()).toEqual([]);
  });

  it('keeps the round when a reload has no answer', async () => {
    await openRound(fakeTransport({ agencies: [fakeStop({ left: [parcel('TF-1')] })] }));
    await page.click(texts.parcels.reload);
    await page.fail('GET', TRANSPORT, 503);

    expect(page.alert).toContain(en.noAnswer.load.text);
    expect(page.element.textContent).toContain('TF-1');
  });
});
