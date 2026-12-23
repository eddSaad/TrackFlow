import { TranslocoTestingModule } from '@jsverse/transloco';
import ar from '../../../../public/i18n/ar.json';
import en from '../../../../public/i18n/en.json';
import fr from '../../../../public/i18n/fr.json';

export const TRANSLATIONS = { en, fr, ar };

export function translationsForTests() {
  return TranslocoTestingModule.forRoot({
    langs: TRANSLATIONS,
    translocoConfig: {
      availableLangs: ['en', 'fr', 'ar'],
      defaultLang: 'en',
      reRenderOnLangChange: true,
    },
    preloadLangs: true,
  });
}
