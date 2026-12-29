import { addDays, isSunday, networkDay, networkTime } from '../time/network-time';
import { HALF_DAYS, HalfDay } from './collection.models';

// The backend checks both again.
const MAX_DAYS_AHEAD = 7;
const END_OF: Record<HalfDay, string> = { MORNING: '13:00', AFTERNOON: '18:00' };

/** The half-days of this day that are not over, in the time of the agencies. */
export function halfDaysOf(day: string, now: Date): HalfDay[] {
  const today = networkDay(now);
  if (day !== today) {
    return day > today ? [...HALF_DAYS] : [];
  }
  return HALF_DAYS.filter((halfDay) => networkTime(now) < END_OF[halfDay]);
}

/** The days that the agent can offer to a sender: there is no visit on Sunday. */
export function visitDays(now: Date): string[] {
  const today = networkDay(now);
  return Array.from({ length: MAX_DAYS_AHEAD + 1 }, (_, days) => addDays(today, days)).filter(
    (day) => !isSunday(day) && halfDaysOf(day, now).length > 0,
  );
}
