import { halfDaysOf, visitDays } from './visit-days';

// In July, Morocco is one hour ahead of UTC. The 27th of July 2026 is a Monday.
const at = (instant: string) => new Date(instant);

describe('days of a visit', () => {
  it('offers today and the next 7 days, without Sunday', () => {
    expect(visitDays(at('2026-07-27T08:00:00Z'))).toEqual([
      '2026-07-27',
      '2026-07-28',
      '2026-07-29',
      '2026-07-30',
      '2026-07-31',
      '2026-08-01',
      '2026-08-03',
    ]);
  });

  it('starts on Monday when today is Sunday', () => {
    expect(visitDays(at('2026-07-26T08:00:00Z'))[0]).toBe('2026-07-27');
  });

  it.each([
    ['2026-07-27T11:59:59Z', ['MORNING', 'AFTERNOON']],
    ['2026-07-27T12:00:00Z', ['AFTERNOON']],
    ['2026-07-27T16:59:59Z', ['AFTERNOON']],
    ['2026-07-27T17:00:00Z', []],
  ])('at %s, today still has %j', (now, halfDays) => {
    expect(halfDaysOf('2026-07-27', at(now))).toEqual(halfDays);
    expect(visitDays(at(now)).includes('2026-07-27')).toBe(halfDays.length > 0);
  });

  it('changes of day at midnight in Morocco, not at midnight UTC', () => {
    expect(visitDays(at('2026-07-27T22:59:00Z'))[0]).toBe('2026-07-28');
    // Tuesday 00:30 in Morocco, still Monday in UTC.
    const afterMidnight = at('2026-07-27T23:30:00Z');
    expect(halfDaysOf('2026-07-27', afterMidnight)).toEqual([]);
    expect(halfDaysOf('2026-07-28', afterMidnight)).toEqual(['MORNING', 'AFTERNOON']);
    expect(visitDays(afterMidnight).at(-1)).toBe('2026-08-04');
  });
});
