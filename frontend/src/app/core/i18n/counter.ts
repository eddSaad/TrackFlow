import { inject, Injectable } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Language, LanguageService } from './language.service';

export type Countable =
  'parcels' | 'days' | 'hours' | 'calls' | 'failedTries' | 'otherParcels' | 'visits';

const FORMATS: Record<Language, Intl.NumberFormat> = {
  en: new Intl.NumberFormat('en-GB'),
  fr: new Intl.NumberFormat('fr-FR'),
  ar: new Intl.NumberFormat('ar-MA'),
};

/** Writes "1 parcel" or "2 parcels". Arabic has six forms, so each one has its own text. */
@Injectable({ providedIn: 'root' })
export class Counter {
  private readonly transloco = inject(TranslocoService);
  private readonly language = inject(LanguageService).current;

  count(value: number, noun: Countable): string {
    const language = this.language();
    const form = new Intl.PluralRules(language).select(value);
    return this.transloco.translate(
      `counts.${noun}.${form}`,
      { count: FORMATS[language].format(value) },
      language,
    );
  }
}
