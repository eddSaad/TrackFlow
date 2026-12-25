import { outcomeOf } from './after-failure';

describe('outcomeOf', () => {
  it.each([
    ['ABSENT', 1, 'tryAgain'],
    ['NO_PHONE_ANSWER', 2, 'tryAgain'],
    ['WRONG_ADDRESS', 2, 'correctAddress'],
    ['ABSENT', 3, 'agency'],
    ['NO_PHONE_ANSWER', 3, 'agency'],
    ['WRONG_ADDRESS', 3, 'agency'],
    ['PREFERS_AGENCY', 1, 'agency'],
    ['REFUSED', 3, 'sender'],
    ['NOT_ATTEMPTED', 3, 'notCounted'],
  ] as const)('%s at try %i: %s', (reason, tryNumber, outcome) => {
    expect(outcomeOf(reason, tryNumber)).toBe(outcome);
  });
});
