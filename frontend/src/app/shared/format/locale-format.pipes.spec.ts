import { networkDay } from '../../core/time/network-time';
import {
  LocalDateTimePipe,
  LocalDayPipe,
  LocalNumberPipe,
  RoundTimePipe,
  ShortDayPipe,
} from './locale-format.pipes';

describe('format pipes', () => {
  it('writes a day in each language, without a time zone shift', () => {
    const pipe = new LocalDayPipe();
    const expected = (locale: string) =>
      new Date(2027, 0, 6).toLocaleDateString(locale, {
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      });

    expect(pipe.transform('2027-01-06', 'en')).toBe('6 January 2027');
    expect(pipe.transform('2027-01-06', 'fr')).toBe('6 janvier 2027');
    expect(pipe.transform('2027-01-06', 'ar')).toBe(expected('ar-MA'));
  });

  it('writes a day with its weekday', () => {
    expect(new LocalDayPipe().transform('2026-12-28', 'en', 'long')).toBe(
      'Monday, 28 December 2026',
    );
    expect(new LocalDayPipe().transform('2026-12-28', 'fr', 'long')).toBe('lundi 28 décembre 2026');
  });

  it('writes a day without its year', () => {
    expect(new ShortDayPipe().transform('2026-12-28', 'en')).toBe('28 December');
    expect(new ShortDayPipe().transform('2026-12-28', 'fr')).toBe('28 décembre');
    expect(new ShortDayPipe().transform('2026-12-28', 'en', 'short')).toBe('28 Dec');
  });

  it('does not fail on a date that cannot be read', () => {
    expect(new LocalDayPipe().transform('275760-12-31', 'en')).toBe('275760-12-31');
  });

  it('writes a moment with its time', () => {
    const text = new LocalDateTimePipe().transform(
      new Date(2026, 11, 22, 14, 5).toISOString(),
      'en',
    );

    expect(text).toContain('22 December 2026');
    expect(text).toContain('14:05');
  });

  it('uses the decimal separator of the language', () => {
    expect(new LocalNumberPipe().transform(2.5, 'en')).toBe('2.5');
    expect(new LocalNumberPipe().transform(2.5, 'fr')).toBe('2,5');
  });

  it('shows the day of a round only when it is not today', () => {
    const pipe = new RoundTimePipe();
    expect(pipe.transform(`${networkDay()}T09:05:00`, 'fr')).toBe('09:05');
    expect(pipe.transform('2026-01-02T00:30:00', 'en')).toBe('2 January 2026 at 00:30');
    expect(pipe.transform('2026-01-02T00:30:00', 'fr')).toBe('2 janvier 2026 à 00:30');
  });
});
