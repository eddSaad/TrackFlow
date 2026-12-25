import { FailureReason } from '../shipments/delivery.models';
import { NextStep, TransportDriver } from '../transports/transport.models';

/** A parcel to deliver at the home of its recipient. */
export interface HomeParcel {
  trackingNumber: string;
  weightKg: number;
  recipient: { name: string; phone: string };
  streetAddress: string;
  expectedDeliveryDate: string;
  /** Only the failures that count. */
  failedTries: number;
  lastFailureReason: FailureReason | null;
  /** The parcel cannot be given to a driver before that. */
  addressToCorrect: boolean;
  /** Null while no driver has the parcel. */
  driver: TransportDriver | null;
}

export interface Homes {
  toGive: HomeParcel[];
  /** Given to a driver who has not taken them yet. */
  given: HomeParcel[];
  out: HomeParcel[];
}

export interface DriverParcels {
  driverId: string;
  trackingNumbers: string[];
}

export interface ReturnedParcel {
  trackingNumber: string;
  weightKg: number;
  reason: FailureReason;
  failedTries: number;
  nextStep: NextStep;
}

/** The parcels that a driver must bring back to the warehouse. */
export interface HomeReturns {
  driver: TransportDriver;
  parcels: ReturnedParcel[];
}
