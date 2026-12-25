import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { ParcelToDeliver } from '../../../core/deliveries/driver.models';
import { fakeDeliveries, fakeFailed, fakeToDeliver } from '../../../core/deliveries/driver.testing';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES } from '../../../core/network/network.testing';
import { FAILURE_REASONS } from '../../../core/shipments/delivery.models';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { DELIVERIES, openDriverPage } from '../driver-page.testing';

const texts = TRANSLATIONS.en;
const en = texts.driver;
const DELIVERED = `${DELIVERIES}/TF-1/delivered`;
const FAILED = `${DELIVERIES}/TF-1/failed`;

describe('ParcelPage', () => {
  let page: PageForTests;

  async function open(changes: Partial<ParcelToDeliver> = {}): Promise<void> {
    page = await openDriverPage('/driver/deliveries/TF-1', 'MOTORBIKE');
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
    await page.answer(
      'GET',
      DELIVERIES,
      fakeDeliveries({ toDeliver: [fakeToDeliver('TF-1', changes)] }),
    );
  }

  /** The page of the list is loaded the first time that it opens. */
  async function answerList(): Promise<void> {
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/driver/deliveries'));
    await page.settle();
    await page.answer('GET', DELIVERIES, fakeDeliveries());
  }

  const link = (text: string) =>
    [...page.element.querySelectorAll('a')].find((item) => textOf(item) === text)!;
  const nextStep = () => textOf(page.dialog!.querySelector('.next')!);

  async function saveFailure(reason: string): Promise<void> {
    await page.click(en.failed.open);
    await page.choose(reason);
    await page.click(en.failed.confirm);
  }

  afterEach(() => page.backend.verify());

  it('shows where to go and who to call', async () => {
    await open({ streetAddress: '12 rue A & B', tryNumber: 3 });

    expect(textOf(page.element.querySelector('h2')!)).toBe('12 rue A & B');
    const text = textOf(page.element.querySelector('section')!);
    for (const part of ['TF-1', 'Marrakech', 'Hind Recipient', '06 12 34 56 78', '3 kg']) {
      expect(text).toContain(part);
    }
    expect(text).toContain('3rd and last try');
    expect(link(en.parcel.call).getAttribute('href')).toBe('tel:0612345678');
    const map = link(en.parcel.map);
    expect(map.target).toBe('_blank');
    expect(map.rel).toBe('noopener noreferrer');
    expect(map.href).toBe(
      'https://www.google.com/maps/search/?api=1&query=12%20rue%20A%20%26%20B%2C%20Marrakech',
    );
  });

  it('saves a delivery to the recipient, then returns to the list', async () => {
    await open();
    await page.click(en.delivered.open);
    await page.click(en.delivered.confirm);
    expect(page.dialog?.textContent).toContain(texts.validation.required);

    await page.choose('RECIPIENT');
    await page.click(en.delivered.confirm);
    const { request } = await page.answer('POST', DELIVERED, null);
    expect(request.body).toEqual({ receivedBy: 'RECIPIENT', name: null });
    await answerList();

    expect(page.success).toBe('Parcel TF-1 is delivered.');
    expect(document.activeElement?.contains(page.element.querySelector('.message'))).toBe(true);
  });

  it('needs the name of another person', async () => {
    await open();
    await page.click(en.delivered.open);
    await page.choose('OTHER');
    await page.click(en.delivered.confirm);
    expect(page.dialog?.textContent).toContain(texts.validation.required);

    await page.fill({ 'receiver-name': 'x'.repeat(101) });
    await page.click(en.delivered.confirm);
    expect(page.dialog?.textContent).toContain('Use 100 characters at most.');

    await page.fill({ 'receiver-name': ' Nora Neighbour ' });
    await page.click(en.delivered.confirm);
    const { request } = await page.answer('POST', DELIVERED, null);
    expect(request.body).toEqual({ receivedBy: 'OTHER', name: 'Nora Neighbour' });
    await answerList();
  });

  it('offers the six reasons, and says what happens next', async () => {
    await open();
    await page.click(en.failed.open);
    expect([...page.dialog!.querySelectorAll('label')].map(textOf)).toEqual(
      FAILURE_REASONS.map((reason) => texts.failureReasons[reason]),
    );
    expect(nextStep()).toBe('');

    for (const [reason, next] of [
      ['ABSENT', en.failed.next.tryAgain],
      ['WRONG_ADDRESS', en.failed.next.correctAddress],
      ['PREFERS_AGENCY', en.failed.next.agency],
      ['REFUSED', en.failed.next.sender],
      ['NOT_ATTEMPTED', en.failed.next.notCounted],
    ]) {
      await page.choose(reason);
      expect(nextStep()).toBe(next);
    }
  });

  it('announces the agency at the third counted failure', async () => {
    await open({ tryNumber: 3 });
    await page.click(en.failed.open);
    await page.choose('ABSENT');
    expect(nextStep()).toContain('15 days');

    await page.click(en.failed.confirm);
    const { request } = await page.answer('POST', FAILED, fakeFailed('TF-1', { next: 'AGENCY' }));
    expect(request.body).toEqual({ reason: 'ABSENT' });
    await answerList();
    expect(page.success).toBe(en.failed.done.AGENCY.replace('{{number}}', 'TF-1'));
  });

  it('keeps the choice without an answer, and can try again', async () => {
    await open();
    await saveFailure('REFUSED');
    page.request('POST', FAILED).error(new ProgressEvent('error'));
    await page.settle();

    expect(page.alert).toContain(en.noAnswer.change.text);
    expect(page.dialog!.querySelector<HTMLInputElement>('input:checked')?.value).toBe('REFUSED');
    await page.click(en.failed.confirm);
    await page.answer('POST', FAILED, fakeFailed('TF-1', { reason: 'REFUSED', next: 'SENDER' }));
    await answerList();
  });

  it.each([404, 409])('on a %i, explains that the parcel is gone', async (status) => {
    await open();
    await saveFailure('ABSENT');
    await page.fail('POST', FAILED, status);
    expect(page.alert).toContain(en.parcel.gone.title);

    await page.click(texts.parcels.reload, page.dialog!);
    await page.answer('GET', DELIVERIES, fakeDeliveries());
    expect(page.dialog).toBeNull();
    expect(page.alert).toContain(en.parcel.gone.text);
    expect(page.buttons(en.delivered.open)).toEqual([]);
  });

  it('opened with a parcel of another driver, links to the list', async () => {
    page = await openDriverPage('/driver/deliveries/TF-404', 'VAN');
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
    await page.answer('GET', DELIVERIES, fakeDeliveries({ toDeliver: [fakeToDeliver('TF-1')] }));

    expect(page.alert).toContain(en.parcel.gone.title);
    expect(page.element.querySelector('[role=alert] a')?.getAttribute('href')).toBe(
      '/driver/deliveries',
    );
  });
});
