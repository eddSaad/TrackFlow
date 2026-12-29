import { TestBed } from '@angular/core/testing';
import { Counter } from './counter';
import { LanguageService } from './language.service';
import { translationsForTests } from './translations.testing';

describe('Counter', () => {
  it.each([
    ['en', ['0 parcels', '1 parcel', '2 parcels', '11 parcels']],
    ['fr', ['0 colis', '1 colis', '2 colis', '11 colis']],
    ['ar', ['0 طرد', 'طرد واحد', 'طردين', '11 طردًا']],
  ])('counts the parcels in %s', async (language, expected) => {
    localStorage.clear();
    TestBed.configureTestingModule({ imports: [translationsForTests()] });
    const languages = TestBed.inject(LanguageService);
    languages.use(language);
    await vi.waitFor(() => expect(languages.current()).toBe(language));
    const counter = TestBed.inject(Counter);

    expect([0, 1, 2, 11].map((value) => counter.count(value, 'parcels'))).toEqual(expected);
    expect([1, 2, 3].map((value) => counter.count(value, 'visits'))).toEqual(
      {
        en: ['1 visit', '2 visits', '3 visits'],
        fr: ['1 passage', '2 passages', '3 passages'],
        ar: ['زيارة واحدة', 'زيارتين', '3 زيارات'],
      }[language],
    );
    expect(counter.count(3, 'days')).toBe({ en: '3 days', fr: '3 jours', ar: '3 أيام' }[language]);
  });
});
