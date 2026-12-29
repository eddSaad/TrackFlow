// The rounds and the last days are in the time of the agencies, whatever the settings of the computer are.
const TIME_ZONE = 'Africa/Casablanca';
const DAY_MS = 24 * 60 * 60 * 1000;

/** Such as "2026-12-24". */
export function networkDay(instant = new Date()): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: TIME_ZONE }).format(instant);
}

/** Such as "09:05". */
export function networkTime(instant = new Date()): string {
  return new Intl.DateTimeFormat('en-GB', {
    timeZone: TIME_ZONE,
    hour: '2-digit',
    minute: '2-digit',
  }).format(instant);
}

export function isSunday(day = networkDay()): boolean {
  return new Date(day).getUTCDay() === 0;
}

/** The day that comes this number of days later. */
export function addDays(day: string, days: number): string {
  return new Date(Date.parse(day) + days * DAY_MS).toISOString().slice(0, 10);
}

/** 0 on the last day, negative after it. */
export function daysUntil(day: string, today = networkDay()): number {
  return Math.round((Date.parse(day) - Date.parse(today)) / DAY_MS);
}
