import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideTransloco, TranslocoService } from '@jsverse/transloco';
import { LanguageSwitcher } from '../../shared/ui/language-switcher/language-switcher';
import { Language, LANGUAGES, LanguageService } from './language.service';
import { TranslationLoader } from './translation-loader';
import { TRANSLATIONS } from './translations.testing';

describe('LanguageService', () => {
  let service: LanguageService;
  let server: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem('trackflow.language', 'fr');
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideTransloco({
          config: {
            availableLangs: [...LANGUAGES],
            defaultLang: 'en',
            reRenderOnLangChange: true,
          },
          loader: TranslationLoader,
        }),
      ],
    });
    service = TestBed.inject(LanguageService);
    server = TestBed.inject(HttpTestingController);
  });

  // Also proves that a file is never downloaded twice.
  afterEach(() => server.verify());

  function arrive(language: Language): void {
    server.expectOne(`/i18n/${language}.json`).flush(TRANSLATIONS[language]);
  }

  function fail(language: Language): void {
    for (let attempt = 0; attempt < 3; attempt++) {
      server.expectOne(`/i18n/${language}.json`).error(new ProgressEvent('error'));
    }
  }

  function startInFrench(): void {
    service.init().subscribe();
    arrive('fr');
  }

  /** The text, the dates (`current`), lang, dir and the saved choice. */
  function page() {
    const { lang, dir } = document.documentElement;
    return {
      text: TestBed.inject(TranslocoService).translate('agent.history.title'),
      dates: service.current(),
      lang,
      dir,
      saved: localStorage.getItem('trackflow.language'),
    };
  }

  const pageIn = (language: Language) => ({
    text: TRANSLATIONS[language].agent.history.title,
    dates: language,
    lang: language,
    dir: language === 'ar' ? 'rtl' : 'ltr',
    saved: language,
  });

  it('changes nothing before the file is loaded, then changes everything', () => {
    startInFrench();

    service.use('ar');
    expect(service.requested()).toBe('ar');
    expect(page()).toEqual(pageIn('fr'));

    arrive('ar');
    expect(page()).toEqual(pageIn('ar'));
  });

  it('keeps the current language when the file fails to load, and can try again', () => {
    startInFrench();

    service.use('ar');
    fail('ar');
    expect(page()).toEqual(pageIn('fr'));
    expect(service.requested()).toBe('fr');

    service.use('ar');
    expect(page()).toEqual(pageIn('fr'));
    arrive('ar');
    expect(page()).toEqual(pageIn('ar'));
  });

  it.each([
    ['first', ['ar', 'en']],
    ['last', ['en', 'ar']],
  ] as [string, Language[]][])(
    'keeps the last choice when its file arrives %s',
    (_order, [first, second]) => {
      startInFrench();

      service.use('en');
      service.use('ar');
      // The file of the last choice is "ar".
      arrive(first);
      arrive(second);

      expect(page()).toEqual(pageIn('ar'));
    },
  );

  it('ignores a file that is still loading when the user goes back', () => {
    startInFrench();

    service.use('ar');
    service.use('fr');
    arrive('ar');

    expect(page()).toEqual(pageIn('fr'));
    expect(service.requested()).toBe('fr');
  });

  it('waits for the file at startup, and still starts if it fails', () => {
    const complete = vi.fn();
    service.init().subscribe({ complete });
    expect(complete).not.toHaveBeenCalled();

    fail('fr');
    expect(complete).toHaveBeenCalled();
    expect(service.current()).toBe('en');
  });

  it('puts the drop-down back on the current language after a failure', async () => {
    startInFrench();
    const fixture = TestBed.createComponent(LanguageSwitcher);
    await fixture.whenStable();
    const select = (fixture.nativeElement as HTMLElement).querySelector('select')!;

    select.value = 'ar';
    select.dispatchEvent(new Event('change'));
    await fixture.whenStable();
    expect(select.value).toBe('ar');

    fail('ar');
    await fixture.whenStable();
    expect(select.value).toBe('fr');
    expect(select.getAttribute('aria-label')).toBe(TRANSLATIONS.fr.language.label);

    service.use('ar');
    arrive('ar');
    await fixture.whenStable();
    expect(select.value).toBe('ar');
    expect(select.getAttribute('aria-label')).toBe(TRANSLATIONS.ar.language.label);
  });
});
