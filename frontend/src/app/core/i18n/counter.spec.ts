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
    expect(counter.count(3, 'days')).toBe({ en: '3 days', fr: '3 jours', ar: '3 أيام' }[language]);
  });
});
