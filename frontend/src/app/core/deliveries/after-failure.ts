import { FailureReason } from '../shipments/delivery.models';

export const LAST_TRY = 3;

/** Translation key, under "driver.failed.next", of what happens after a failure. The backend decides it again. */
export type FailureOutcome = 'tryAgain' | 'notCounted' | 'correctAddress' | 'agency' | 'sender';

export function outcomeOf(reason: FailureReason, tryNumber: number): FailureOutcome {
  switch (reason) {
    case 'PREFERS_AGENCY':
      return 'agency';
    case 'REFUSED':
      return 'sender';
    case 'NOT_ATTEMPTED':
      return 'notCounted';
    default:
      if (tryNumber >= LAST_TRY) {
        return 'agency';
      }
      return reason === 'WRONG_ADDRESS' ? 'correctAddress' : 'tryAgain';
  }
}
