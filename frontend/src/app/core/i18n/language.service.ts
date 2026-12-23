import { DOCUMENT, inject, Injectable, signal } from '@angular/core';
import { Translation, TRANSLOCO_LOADER, TranslocoService } from '@jsverse/transloco';
import { catchError, EMPTY, from, map, Observable, Subscription } from 'rxjs';

export const LANGUAGES = ['en', 'fr', 'ar'] as const;
export type Language = (typeof LANGUAGES)[number];

export const DEFAULT_LANGUAGE: Language = 'en';

const STORAGE_KEY = 'trackflow.language';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private readonly transloco = inject(TranslocoService);
  private readonly loader = inject(TRANSLOCO_LOADER);
  private readonly document = inject(DOCUMENT);
  private readonly activeLanguage = signal<Language>(DEFAULT_LANGUAGE);
  private readonly requestedLanguage = signal<Language>(DEFAULT_LANGUAGE);
  private pendingChange = Subscription.EMPTY;

  /** Language of everything on the page: text, dates, lang and dir. */
  readonly current = this.activeLanguage.asReadonly();

  /** Last choice of the user. Differs from `current` only while its translation file loads. */
  readonly requested = this.requestedLanguage.asReadonly();

  /** The application starts when this completes, so the first page is already in the right language. */
  init(): Observable<void> {
    const saved = localStorage.getItem(STORAGE_KEY);
    const browser = navigator.language.split('-')[0];
    return this.change([saved, browser].find(isLanguage) ?? DEFAULT_LANGUAGE);
  }

  use(language: string): void {
    if (isLanguage(language)) {
      this.pendingChange.unsubscribe(); // the last choice wins
      this.pendingChange = this.change(language).subscribe(() =>
        localStorage.setItem(STORAGE_KEY, language),
      );
    }
  }

  /** Emits once the page is in the new language. Emits nothing if the file cannot be loaded. */
  private change(language: Language): Observable<void> {
    this.requestedLanguage.set(language);
    // Not transloco.load(): after a failure, it changes the active language by itself.
    return from(this.loader.getTranslation(language)).pipe(
      map((translation) => this.apply(language, translation)),
      catchError(() => {
        this.requestedLanguage.set(this.activeLanguage());
        return EMPTY;
      }),
    );
  }

  private apply(language: Language, translation: Translation): void {
    // The text must be ready before the language changes, or the page would show keys.
    this.transloco.setTranslation(translation, language, { emitChange: false });
    this.activeLanguage.set(language);
    this.transloco.setActiveLang(language);
    this.document.documentElement.lang = language;
    this.document.documentElement.dir = language === 'ar' ? 'rtl' : 'ltr';
  }
}

function isLanguage(value: string | null): value is Language {
  return LANGUAGES.some((language) => language === value);
}
