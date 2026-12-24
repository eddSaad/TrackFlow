import { TestBed } from '@angular/core/testing';
import { LANGUAGES, LanguageService } from '../../../core/i18n/language.service';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { SHIPMENT_STATUSES } from '../../../core/shipments/shipment.models';
import { StatusBadge } from './status-badge';

describe('StatusBadge', () => {
  const cases = LANGUAGES.flatMap((language) =>
    SHIPMENT_STATUSES.map((status) => [language, status] as const),
  );

  it.each(cases)('in %s, shows %s with an icon and a label', async (language, status) => {
    TestBed.configureTestingModule({ imports: [StatusBadge, translationsForTests()] });
    TestBed.inject(LanguageService).use(language);
    const fixture = TestBed.createComponent(StatusBadge);
    fixture.componentRef.setInput('status', status);
    await fixture.whenStable();
    const badge = fixture.nativeElement as HTMLElement;
    const label = TRANSLATIONS[language].statuses[status];

    expect(label).toBeTruthy();
    expect(badge.textContent?.trim()).toBe(label);
    expect(badge.querySelector('path')?.getAttribute('d')).toBeTruthy();
  });

  it('has 12 statuses, with 12 different labels in each language', () => {
    expect(SHIPMENT_STATUSES).toHaveLength(12);
    for (const language of LANGUAGES) {
      expect(new Set(Object.values(TRANSLATIONS[language].statuses)).size).toBe(12);
    }
  });
});
