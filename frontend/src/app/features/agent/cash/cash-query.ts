import { networkDay } from '../../../core/time/network-time';

/** A day that can have cash, or null: the date can be typed by hand, in the URL too, and be unfinished. */
export function toCashDay(value: string | undefined): string | null {
  const isDay = /^20\d\d-\d\d-\d\d$/.test(value ?? '') && !Number.isNaN(Date.parse(value!));
  return isDay && value! <= networkDay() ? value! : null;
}

export function toOnlyMine(value: string | undefined): boolean {
  return value === 'true';
}
