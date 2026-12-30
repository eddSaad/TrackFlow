import { Pipe, PipeTransform } from '@angular/core';
import { Language } from '../../core/i18n/language.service';
import { networkDay } from '../../core/time/network-time';

const LOCALES: Record<Language, string> = { en: 'en-GB', fr: 'fr-FR', ar: 'ar-MA' };

const DAY: Intl.DateTimeFormatOptions = { day: 'numeric', month: 'long', year: 'numeric' };
const DAY_AND_TIME: Intl.DateTimeFormatOptions = { ...DAY, hour: '2-digit', minute: '2-digit' };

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

/** The same day without its year, for a day that is near. */
@Pipe({ name: 'shortDay' })
export class ShortDayPipe implements PipeTransform {
  transform(day: string, language: Language, month: 'long' | 'short' = 'long'): string {
    const options: Intl.DateTimeFormatOptions = { day: 'numeric', month, timeZone: 'UTC' };
    return new Intl.DateTimeFormat(LOCALES[language], options).format(new Date(day));
  }
}

/** Day of a moment, in the time of the agencies, without its year. */
@Pipe({ name: 'shortDayOf' })
export class ShortDayOfPipe implements PipeTransform {
  private readonly shortDay = new ShortDayPipe();

  transform(instant: string, language: Language): string {
    return this.shortDay.transform(networkDay(new Date(instant)), language);
  }
}

/** Formats a moment, in the time zone of the user. */
@Pipe({ name: 'localDateTime' })
export class LocalDateTimePipe implements PipeTransform {
  transform(instant: string, language: Language): string {
    const format = new Intl.DateTimeFormat(LOCALES[language], DAY_AND_TIME);
    return format.format(new Date(instant));
  }
}

/** Time of a round such as "2026-12-25T12:00:00", with its day when it is not today. Already in the time of the agencies. */
@Pipe({ name: 'roundTime' })
export class RoundTimePipe implements PipeTransform {
  transform(scheduledAt: string, language: Language): string {
    const [day, time] = scheduledAt.split('T');
    if (day === networkDay()) {
      return time.slice(0, 5);
    }
    const format = new Intl.DateTimeFormat(LOCALES[language], { ...DAY_AND_TIME, timeZone: 'UTC' });
    return format.format(new Date(`${scheduledAt}Z`));
  }
}

@Pipe({ name: 'localNumber' })
export class LocalNumberPipe implements PipeTransform {
  /** With `exceptZero`, a positive number has its sign too, on the right side in every language. */
  transform(value: number, language: Language, signDisplay?: 'exceptZero'): string {
    const options: Intl.NumberFormatOptions = { maximumFractionDigits: 3, signDisplay };
    return new Intl.NumberFormat(LOCALES[language], options).format(value);
  }
}
