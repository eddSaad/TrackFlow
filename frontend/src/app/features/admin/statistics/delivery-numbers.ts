import { Countable } from '../../../core/i18n/counter';
import { ParcelNumbers } from '../../../core/statistics/statistics.models';

const LOW_SUCCESS = 80;
const HOURS_PER_DAY = 24;
const FIRST_HOURS_IN_DAYS = 48;

/** Tries that end with a delivery, in whole percent. Null without any try. */
export function successPercent({ homeTries, homeDeliveries }: ParcelNumbers): number | null {
  return homeTries > 0 ? Math.round((homeDeliveries * 100) / homeTries) : null;
}

/** For the rounded percent, so that "80%" is never called low. */
export function isLowSuccess(percent: number): boolean {
  return percent < LOW_SUCCESS;
}

/** In hours, or in days with one decimal when it is long. */
export function readableTime(hours: number): { value: number; noun: Countable } {
  return hours < FIRST_HOURS_IN_DAYS
    ? { value: hours, noun: 'hours' }
    : { value: Math.round((hours * 10) / HOURS_PER_DAY) / 10, noun: 'days' };
}
