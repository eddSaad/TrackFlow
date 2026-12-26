import { HttpErrorResponse } from '@angular/common/http';
import { expectedAmountOf } from './expected-amount';

describe('expectedAmountOf', () => {
  const conflict = (error: unknown) => new HttpErrorResponse({ status: 409, error });

  it.each([79, 0])('reads the right amount: %i', (expectedAmount) => {
    expect(expectedAmountOf(conflict({ message: 'Wrong amount', expectedAmount }))).toBe(
      expectedAmount,
    );
  });

  it.each([
    conflict({ message: 'Another conflict' }),
    conflict(null),
    conflict({ expectedAmount: null }),
    new Error('not HTTP'),
  ])('is null for another error', (error) => {
    expect(expectedAmountOf(error)).toBeNull();
  });
});
