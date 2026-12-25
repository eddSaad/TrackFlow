import { FailureReason, Receiver } from '../shipments/delivery.models';
import { Parcel } from '../transports/parcel.models';

/** Where a parcel goes when the driver brings it back. */
export type AfterFailure = 'TRY_AGAIN' | 'AGENCY' | 'SENDER';

export interface ParcelToTake {
  trackingNumber: string;
  weightKg: number;
  streetAddress: string;
}

export interface ParcelToDeliver extends ParcelToTake {
  recipient: { name: string; phone: string };
  cityCode: string;
  /** 1 for the first try. Only the failures that count add one. */
  tryNumber: number;
}

export interface FailedParcel {
  trackingNumber: string;
  weightKg: number;
  reason: FailureReason;
  next: AfterFailure;
}

export interface DriverDeliveries {
  toTake: ParcelToTake[];
  toDeliver: ParcelToDeliver[];
  toBringBack: FailedParcel[];
}

export interface Delivered {
  receivedBy: Receiver;
  /** Only for another person than the recipient. */
  name: string | null;
}

/** What a driver does at an agency of the round. The agency moves the parcels from one list to the other. */
export interface DriverStop {
  agencyId: string;
  agencyName: string;
  toLeave: Parcel[];
  left: Parcel[];
  toPickUp: Parcel[];
  taken: Parcel[];
}

/** The van or the truck that the driver drives now. */
export interface DriverTransport {
  type: 'ROUND' | 'TRIP';
  departure: string;
  /** Time of a round, in the time of the agencies: "2026-12-25T12:00:00". Null for a trip. */
  scheduledAt: string | null;
  agencies: DriverStop[];
  /** Null for a round. */
  destinationCityCode: string | null;
  parcels: Parcel[];
}
