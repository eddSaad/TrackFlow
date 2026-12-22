import { DOCUMENT, inject, Injectable, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';

export const LANGUAGES = ['en', 'fr', 'ar'] as const;
export type Language = (typeof LANGUAGES)[number];

export const DEFAULT_LANGUAGE: Language = 'en';

const STORAGE_KEY = 'trackflow.language';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private readonly transloco = inject(TranslocoService);
  private readonly document = inject(DOCUMENT);
  private readonly activeLanguage = signal<Language>(DEFAULT_LANGUAGE);

  readonly current = this.activeLanguage.asReadonly();

  init(): void {
    const saved = localStorage.getItem(STORAGE_KEY);
    const browser = navigator.language.split('-')[0];
    this.apply([saved, browser].find(isLanguage) ?? DEFAULT_LANGUAGE);
  }

  use(language: string): void {
    if (isLanguage(language)) {
      localStorage.setItem(STORAGE_KEY, language);
      this.apply(language);
    }
  }

  private apply(language: Language): void {
    this.activeLanguage.set(language);
    this.transloco.setActiveLang(language);
    this.document.documentElement.lang = language;
    this.document.documentElement.dir = language === 'ar' ? 'rtl' : 'ltr';
  }
}

function isLanguage(value: string | null): value is Language {
  return LANGUAGES.some((language) => language === value);
}
