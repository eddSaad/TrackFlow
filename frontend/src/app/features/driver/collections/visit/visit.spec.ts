import { TestRequest } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import {
  fakeCollected,
  fakeDriverCollections,
  fakePlannedVisit,
} from '../../../../core/collections/collections.testing';
import { FailedVisit, PlannedVisit } from '../../../../core/collections/driver-collection.models';
import { LANGUAGES } from '../../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../../core/i18n/translations.testing';
import { FAKE_CITIES } from '../../../../core/network/network.testing';
import { FAKE_NUMBER, FAKE_QUOTE } from '../../../../core/shipments/shipment.testing';
import { PageForTests, textOf } from '../../../../shared/testing/page.testing';
import { COLLECTIONS, openDriverPage, readingOf } from '../../driver-page.testing';

const texts = TRANSLATIONS.en;
const en = texts.driver.collections;
const QUOTE = `${COLLECTIONS}/c1/quote`;
const COLLECT = `${COLLECTIONS}/c1/collect`;
const FAILED = `${COLLECTIONS}/c1/failed`;
const QUOTE_DELAY_MS = 400;
const ID_NUMBER = 'CL200001';

const quoteOf = (total: number) => ({ ...FAKE_QUOTE, price: { ...FAKE_QUOTE.price, total } });

describe('VisitPage', () => {
  let page: PageForTests;

  async function open(
    changes: Partial<PlannedVisit> = {},
    type: 'MOTORBIKE' | 'VAN' = 'MOTORBIKE',
  ): Promise<void> {
    page = await openDriverPage('/driver/collections/c1', type);
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
    await page.answer(
      'GET',
      COLLECTIONS,
      fakeDriverCollections({ planned: [fakePlannedVisit('c1', changes)] }),
    );
  }

  async function openForm(type?: 'MOTORBIKE' | 'VAN'): Promise<void> {
    await open({}, type);
    await page.click(en.collect.open);
  }

  async function weigh(weight: string): Promise<TestRequest> {
    await page.fill({ weight });
    vi.advanceTimersByTime(QUOTE_DELAY_MS);
    await page.settle();
    return page.request('POST', QUOTE);
  }

  async function weighAndPrice(weight: string, total: number): Promise<void> {
    (await weigh(weight)).flush(quoteOf(total));
    await page.settle();
  }

  async function tick(label: string): Promise<void> {
    box(label).click();
    await page.settle();
  }

  /** Everything is ready to take a parcel of 12 kg for 84 MAD. */
  async function fillAll(): Promise<void> {
    await openForm();
    await tick(en.collect.matches);
    await weighAndPrice('12', 84);
    await tick('I have 84 MAD in cash');
  }

  /** The list, which is loaded the first time that it opens. */
  async function answerList(): Promise<void> {
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/driver/collections'));
    await page.settle();
    await page.answer('GET', COLLECTIONS, fakeDriverCollections());
  }

  const box = (label: string) => page.box(label, page.element);
  const take = () => page.buttons(en.collect.take)[0];
  const total = () => page.element.querySelector('.price__total')?.textContent;
  const link = (text: string) =>
    [...page.element.querySelectorAll('a')].find((item) => textOf(item) === text);

  beforeEach(() => {
    // Only the delay of the price uses setInterval: Angular keeps its real timers.
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
  });

  afterEach(() => {
    page.backend.verify();
    vi.useRealTimers();
  });

  it('shows where to go and who to call, but not the ID number', async () => {
    await open({ late: true, collectionAddress: '5 rue A & B' });

    const text = readingOf(page.element.querySelector('section')!);
    for (const part of [
      '5 rue A & B',
      'Marrakech',
      'Omar Client',
      '+212600000002',
      'Morning, 9:00 to 13:00',
      'Late',
      'Maârif, Casablanca',
      'Up to 20 kg',
    ]) {
      expect(text).toContain(part);
    }
    expect(page.element.innerHTML).not.toContain(ID_NUMBER);
    expect(link(texts.driver.parcel.call)?.getAttribute('href')).toBe('tel:+212600000002');
    expect(link(texts.driver.parcel.map)?.href).toBe(
      'https://www.google.com/maps/search/?api=1&query=5%20rue%20A%20%26%20B%2C%20Marrakech',
    );
  });

  it('says that the visit is no longer for this driver', async () => {
    page = await openDriverPage('/driver/collections/c1', 'VAN');
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
    await page.answer('GET', COLLECTIONS, fakeDriverCollections());

    expect(page.alert).toContain(en.gone.title);
    expect(link(en.title)?.getAttribute('href')).toBe('/driver/collections');
  });

  describe('at the door', () => {
    it('collects the parcel once, then shows its number', async () => {
      const log = vi.spyOn(console, 'log');
      await openForm();
      expect(readingOf(page.element.querySelector('app-collect-form')!)).toContain(ID_NUMBER);
      expect(document.activeElement?.textContent?.trim()).toBe(en.collect.card);
      await tick(en.collect.matches);
      const quote = await weigh('12');
      expect(quote.request.body).toEqual({ weightKg: 12 });
      quote.flush(quoteOf(84));
      await page.settle();
      expect(total()).toBe('84 MAD');
      await tick('I have 84 MAD in cash');

      take().click();
      take().click();
      await page.settle();
      const { request } = await page.answer(
        'POST',
        COLLECT,
        fakeCollected({ price: { ...FAKE_QUOTE.price, total: 84 } }),
      );
      expect(request.body).toEqual({ idChecked: true, weightKg: 12, cashReceived: 84 });

      const card = readingOf(page.element.querySelector('app-collected-parcel-card')!);
      for (const part of [
        FAKE_NUMBER,
        en.collected.number,
        '84 MAD received in cash',
        en.collected.next,
      ]) {
        expect(card).toContain(part);
      }
      expect(page.element.querySelector('.collected__number')?.getAttribute('dir')).toBe('ltr');
      expect(textOf(document.activeElement!)).toBe(en.collected.title);
      // No way back to the form, and no trace of the ID number.
      expect(page.buttons(en.collect.back)).toEqual([]);
      expect(page.element.innerHTML).not.toContain(ID_NUMBER);
      const stored = JSON.stringify([{ ...sessionStorage }, { ...localStorage }, location.href]);
      expect(stored).not.toContain(ID_NUMBER);
      expect(TestBed.inject(Router).url).not.toContain(ID_NUMBER);
      expect(log).not.toHaveBeenCalled();
    });

    it('needs both ticks, and moves the focus to the missing one', async () => {
      await openForm();
      expect(take().disabled).toBe(true);
      await weighAndPrice('12', 84);

      await page.click(en.collect.take);
      expect(page.element.textContent).toContain(en.collect.matchesMissing);
      expect(page.element.textContent).toContain(en.collect.cashMissing);
      expect(document.activeElement).toBe(box(en.collect.matches));

      await tick(en.collect.matches);
      await page.click(en.collect.take);
      expect(document.activeElement).toBe(box('I have 84 MAD in cash'));
      page.backend.expectNone(COLLECT);
    });

    it('removes the price and the tick when the weight changes', async () => {
      await fillAll();
      await page.fill({ weight: '13' });

      expect(total()).toBeUndefined();
      expect(take().disabled).toBe(true);
      await weighAndPrice('13', 90);
      expect(total()).toBe('90 MAD');
      expect(box('I have 90 MAD in cash').checked).toBe(false);
      expect(box(en.collect.matches).checked).toBe(true);
    });

    it('never lets a late answer replace a newer price', async () => {
      await openForm();
      const late = await weigh('5');
      const newer = await weigh('12');

      expect(late.cancelled).toBe(true);
      newer.flush(quoteOf(84));
      await page.settle();
      expect(total()).toBe('84 MAD');
    });

    it('shows the new price when the server expects another amount', async () => {
      await fillAll();
      await page.click(en.collect.take);
      await page.fail('POST', COLLECT, 409, { expectedAmount: 91 });
      expect(total()).toBeUndefined();
      expect(page.alert).toContain('The price is now 91 MAD.');

      vi.advanceTimersByTime(QUOTE_DELAY_MS);
      await page.settle();
      await page.answer('POST', QUOTE, quoteOf(91));
      expect(total()).toBe('91 MAD');
      expect(box('I have 91 MAD in cash').checked).toBe(false);

      await tick('I have 91 MAD in cash');
      await page.click(en.collect.take);
      const { request } = await page.answer('POST', COLLECT, fakeCollected());
      expect(request.body).toEqual({ idChecked: true, weightKg: 12, cashReceived: 91 });
    });

    it('keeps the values without network, and can send them again', async () => {
      await fillAll();
      await page.click(en.collect.take);
      await page.fail('POST', COLLECT, 503);

      expect(page.alert).toContain(texts.driver.noAnswer.change.text);
      expect(page.value('weight')).toBe('12');
      expect(box(en.collect.matches).checked).toBe(true);
      expect(box('I have 84 MAD in cash').checked).toBe(true);
      await page.click(en.collect.take);
      await page.answer('POST', COLLECT, fakeCollected());
      expect(page.element.textContent).toContain(FAKE_NUMBER);
    });

    it('can ask for the price again without network', async () => {
      await openForm();
      (await weigh('12')).error(new ProgressEvent('error'));
      await page.settle();
      expect(page.alert).toContain(texts.driver.noAnswer.change.title);

      await page.click(texts.parcels.retry);
      vi.advanceTimersByTime(QUOTE_DELAY_MS);
      await page.settle();
      await page.answer('POST', QUOTE, quoteOf(84));
      expect(total()).toBe('84 MAD');
    });

    it.each([404, 409])('explains a visit that is gone after a %i', async (status) => {
      await fillAll();
      await page.click(en.collect.take);
      await page.fail('POST', COLLECT, status);

      expect(page.alert).toContain(en.gone.title);
      expect(take()).toBeUndefined();
      expect(link(en.title)?.getAttribute('href')).toBe('/driver/collections');
    });

    it('explains a visit that is gone when the price is asked', async () => {
      await openForm();
      (await weigh('12')).flush({}, { status: 404, statusText: 'Error' });
      await page.settle();

      expect(page.alert).toContain(en.gone.text);
    });

    it('suggests the reason when the parcel is too heavy for a motorbike', async () => {
      await openForm();
      await page.fill({ weight: '20.5' });
      expect(page.alert).toContain(en.collect.tooHeavy.title);

      await page.click(en.collect.tooHeavy.action);
      const chosen = page.dialog?.querySelector<HTMLInputElement>('input:checked');
      expect(chosen?.value).toBe('TOO_HEAVY');
    });

    it('accepts up to 100 kg in a van', async () => {
      await openForm('VAN');
      await weighAndPrice('100', 300);
      expect(total()).toBe('300 MAD');

      await page.fill({ weight: '101' });
      page.element.querySelector('#weight')!.dispatchEvent(new Event('blur'));
      await page.settle();
      expect(page.element.textContent).toContain(texts.validation.tooHeavy);
      expect(page.buttons(en.collect.tooHeavy.action)).toEqual([]);
    });

    it('goes back to the visit', async () => {
      await openForm();
      await page.click(en.collect.back);

      expect(page.buttons(en.collect.open).length).toBe(1);
      expect(document.activeElement?.tagName).toBe('H2');
    });
  });

  describe('without the parcel', () => {
    async function fail(reason: string, answer: FailedVisit): Promise<void> {
      await open();
      await page.click(en.failed.open);
      await page.choose(reason);
      await page.click(en.failed.confirm);
      const { request } = await page.answer('POST', FAILED, answer);
      expect(request.body).toEqual({ reason });
      await answerList();
    }

    it.each<[string, FailedVisit, string]>([
      [
        'NOBODY_HOME',
        { next: 'TO_CALL_AGAIN', closingReason: null, missedVisits: 1 },
        en.failed.done.TO_CALL_AGAIN,
      ],
      [
        'NO_ANSWER',
        { next: 'CLOSED', closingReason: 'NOT_HOME', missedVisits: 2 },
        en.failed.done.NOT_HOME,
      ],
      [
        'TOO_HEAVY',
        { next: 'PLANNED', closingReason: null, missedVisits: 0 },
        en.failed.done.PLANNED,
      ],
      [
        'SENDER_REFUSES',
        { next: 'CLOSED', closingReason: 'SENDER_REFUSED', missedVisits: 0 },
        en.failed.done.SENDER_REFUSED,
      ],
      [
        'ID_MISMATCH',
        { next: 'CLOSED', closingReason: 'ID_MISMATCH', missedVisits: 0 },
        en.failed.done.ID_MISMATCH,
      ],
    ])('says what happens after %s', async (reason, answer, message) => {
      await fail(reason, answer);

      expect(page.success).toBe(message);
    });

    it('needs a reason', async () => {
      await open();
      await page.click(en.failed.open);
      await page.click(en.failed.confirm);

      expect(page.dialog?.textContent).toContain(texts.validation.required);
      page.backend.expectNone(FAILED);
    });

    it.each([
      ['MOTORBIKE', 5],
      ['VAN', 4],
    ] as const)('offers "Too heavy" only on a motorbike: %s', async (type, count) => {
      await open({}, type);
      await page.click(en.failed.open);

      expect(page.dialog?.querySelectorAll('input').length).toBe(count);
      expect(page.dialog?.querySelector('[value=TOO_HEAVY]') !== null).toBe(type === 'MOTORBIKE');
    });

    it('keeps the reason without network, then explains a visit that is gone', async () => {
      await open();
      await page.click(en.failed.open);
      await page.choose('NOBODY_HOME');
      await page.click(en.failed.confirm);
      await page.fail('POST', FAILED, 503);
      expect(page.alert).toContain(texts.driver.noAnswer.change.text);

      await page.click(en.failed.confirm);
      await page.fail('POST', FAILED, 404);
      expect(page.alert).toContain(en.gone.title);
      await page.click(texts.parcels.reload, page.dialog!);
      await page.answer('GET', COLLECTIONS, fakeDriverCollections());
      expect(page.dialog).toBeNull();
      expect(page.alert).toContain(en.gone.title);
    });
  });

  it.each(LANGUAGES)('has all its texts in %s', async (language) => {
    await openForm();
    await page.use(language);
    const { collect } = TRANSLATIONS[language].driver.collections;
    await weighAndPrice('12', 84);
    await page.click(collect.take);
    expect(page.missingTexts).toEqual([]);

    await page.fill({ weight: '25' });
    await page.click(collect.tooHeavy.action);
    expect(page.missingTexts).toEqual([]);
    expect(page.element.querySelector('dd [dir=ltr]')?.textContent).toBe(ID_NUMBER);
  });
});
