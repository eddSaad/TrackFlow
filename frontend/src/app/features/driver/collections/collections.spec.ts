import {
  fakeCollectedParcel,
  fakeDriverCollections,
  fakePlannedVisit,
} from '../../../core/collections/collections.testing';
import { DriverCollections } from '../../../core/collections/driver-collection.models';
import { LANGUAGES } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { PageForTests } from '../../../shared/testing/page.testing';
import { COLLECTIONS, openDriverPage, readingOf } from '../driver-page.testing';

const texts = TRANSLATIONS.en;
const en = texts.driver.collections;
const FULL: DriverCollections = {
  planned: [
    fakePlannedVisit('c1', { late: true }),
    fakePlannedVisit('c2', { collectionAddress: '2 rue B', moreThan20Kg: true }),
    fakePlannedVisit('c3', { collectionAddress: '3 rue C', halfDay: 'AFTERNOON' }),
    fakePlannedVisit('c4', { collectionAddress: '4 rue D', visitDay: '2099-12-29' }),
  ],
  toBringBack: [fakeCollectedParcel('TF-1'), fakeCollectedParcel('TF-2', { cash: 84 })],
  cash: 139,
};

describe('CollectionsPage of the driver', () => {
  let page: PageForTests;

  async function open(collections = fakeDriverCollections()): Promise<void> {
    page = await openDriverPage('/driver/collections', 'VAN');
    await page.answer('GET', COLLECTIONS, collections);
  }

  afterEach(() => page.backend.verify());

  const cards = () => [...page.element.querySelectorAll('.parcel')].map(readingOf);

  it('shows the cash, then the visits by day and half-day', async () => {
    await open(FULL);

    expect(readingOf(page.element.querySelector('.cash')!)).toBe('Cash with me 139 MAD');
    const titles = [...page.element.querySelectorAll('h2, h3, h4')].map(readingOf);
    expect(titles).toEqual([
      en.planned.title,
      expect.stringContaining('28 December 2099'),
      'Morning, 9:00 to 13:00',
      'Afternoon, 14:00 to 18:00',
      expect.stringContaining('29 December 2099'),
      'Morning, 9:00 to 13:00',
      en.toBringBack.title,
    ]);
    expect(cards()).toEqual([
      '5 rue de la Collecte Omar Client Up to 20 kg Late',
      '2 rue B Omar Client More than 20 kg',
      '3 rue C Omar Client Up to 20 kg',
      '4 rue D Omar Client Up to 20 kg',
      'TF-1 55 MAD 3 kg',
      'TF-2 84 MAD 3 kg',
    ]);
    expect(page.element.querySelector('a.parcel')?.getAttribute('href')).toBe(
      '/driver/collections/c1',
    );
  });

  it('never shows an ID number', async () => {
    await open(FULL);

    expect(page.element.innerHTML).not.toContain('CL200001');
  });

  it('explains empty lists', async () => {
    await open();

    expect(page.element.textContent).toContain('0 MAD');
    expect(page.element.textContent).toContain(en.planned.empty);
    expect(page.element.textContent).toContain(en.toBringBack.empty);
  });

  it('can load the lists again without network', async () => {
    page = await openDriverPage('/driver/collections', 'MOTORBIKE');
    await page.fail('GET', COLLECTIONS, 503);
    expect(page.alert).toContain(texts.driver.noAnswer.load.text);

    await page.click(texts.parcels.retry);
    await page.answer('GET', COLLECTIONS, FULL);
    expect(cards().length).toBe(6);
  });

  it.each(LANGUAGES)('has all its texts in %s', async (language) => {
    await open(FULL);
    await page.use(language);

    expect(page.missingTexts).toEqual([]);
  });
});
