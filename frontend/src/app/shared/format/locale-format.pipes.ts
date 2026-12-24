import { Pipe, PipeTransform } from '@angular/core';
import { Language } from '../../core/i18n/language.service';

const LOCALES: Record<Language, string> = { en: 'en-GB', fr: 'fr-FR', ar: 'ar-MA' };

const DAY: Intl.DateTimeFormatOptions = { day: 'numeric', month: 'long', year: 'numeric' };

/** Formats a calendar day such as "2026-12-23". Read as UTC, so that no time zone can shift it. */
@Pipe({ name: 'localDay' })
export class LocalDayPipe implements PipeTransform {
  transform(day: string, language: Language, weekday?: 'long'): string {
    const date = new Date(day);
    if (Number.isNaN(date.getTime())) {
      return day; // still being typed, or too far in the future
    }
    const options: Intl.DateTimeFormatOptions = { ...DAY, weekday, timeZone: 'UTC' };
    return new Intl.DateTimeFormat(LOCALES[language], options).format(date);
  }
}

/** Formats a moment, in the time zone of the user. */
@Pipe({ name: 'localDateTime' })
export class LocalDateTimePipe implements PipeTransform {
  transform(instant: string, language: Language): string {
    const format = new Intl.DateTimeFormat(LOCALES[language], {
      ...DAY,
      hour: '2-digit',
      minute: '2-digit',
    });
    return format.format(new Date(instant));
  }
}

@Pipe({ name: 'localNumber' })
export class LocalNumberPipe implements PipeTransform {
  transform(value: number, language: Language): string {
    return new Intl.NumberFormat(LOCALES[language], { maximumFractionDigits: 3 }).format(value);
  }
}
