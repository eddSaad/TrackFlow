export const FAILURE_REASONS = [
  'ABSENT',
  'NO_PHONE_ANSWER',
  'WRONG_ADDRESS',
  'PREFERS_AGENCY',
  'REFUSED',
  'NOT_ATTEMPTED',
] as const;
export type FailureReason = (typeof FAILURE_REASONS)[number];

export const RECEIVERS = ['RECIPIENT', 'OTHER'] as const;
export type Receiver = (typeof RECEIVERS)[number];

/** One time that a driver took the parcel to the home of the recipient. */
export interface DeliveryTry {
  driverName: string;
  takenAt: string;
  /** Null, like the result, while the driver has the parcel. */
  finishedAt: string | null;
  result: 'DELIVERED' | 'FAILED' | null;
  /** Null unless the try failed. */
  reason: FailureReason | null;
  /** Null, like the name, unless the parcel was delivered. */
  receivedBy: Receiver | null;
  receivedByName: string | null;
}
