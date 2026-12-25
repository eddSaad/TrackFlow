import { DeliveryMode } from '../shipments/shipment.models';

/** Why a parcel moves: to its recipient, or back to its sender. */
export type MoveReason = 'DELIVERY' | 'RETURN' | 'CANCELED';

export interface Parcel {
  trackingNumber: string;
  weightKg: number;
  reason: MoveReason;
}

/** The agency where a parcel must finally arrive. */
export interface TargetAgency {
  agencyName: string;
  cityCode: string;
}

export interface TripParcel extends Parcel {
  deliveryMode: DeliveryMode;
  target: TargetAgency;
}
