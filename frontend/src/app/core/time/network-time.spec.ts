import { addDays, daysUntil, isSunday, networkDay, networkTime } from './network-time';

describe('network time', () => {
  it('is the time of the agencies, not the one of the computer', () => {
    expect(networkTime(new Date('2026-07-01T09:05:00Z'))).toBe('10:05');
    expect(networkDay(new Date('2026-07-01T23:30:00Z'))).toBe('2026-07-02');
  });

  it.each([
    ['2027-01-08', 5],
    ['2027-01-03', 0],
    ['2027-01-02', -1],
  ])('counts the days until %s', (day, expected) => {
    expect(daysUntil(day, '2027-01-03')).toBe(expected);
  });

  it('adds days, also to the next year', () => {
    expect(addDays('2026-12-28', 0)).toBe('2026-12-28');
    expect(addDays('2026-12-28', 7)).toBe('2027-01-04');
  });

  it('knows Sunday', () => {
    expect(isSunday('2026-12-27')).toBe(true);
    expect(isSunday('2026-12-28')).toBe(false);
  });
});
