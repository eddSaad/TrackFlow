import { Period } from '../../../core/statistics/statistics.models';
import { addDays, networkDay } from '../../../core/time/network-time';

export const PERIOD_LENGTHS = [7, 30] as const;
export type PeriodLength = (typeof PERIOD_LENGTHS)[number];
export const DEFAULT_LENGTH: PeriodLength = 7;

/** The query parameter can be typed by hand: a value that means nothing gives the default. */
export function toPeriodLength(value: string | undefined): PeriodLength {
  return PERIOD_LENGTHS.find((length) => String(length) === value) ?? DEFAULT_LENGTH;
}

/** The last days until today, in the time of the agencies. */
export function lastDays(length: PeriodLength): Period {
  const to = networkDay();
  return { from: addDays(to, 1 - length), to };
}
