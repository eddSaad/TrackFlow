import { DeliveryMode, Quote, ShipmentAgency } from '../shipments/shipment.models';
import {
  ClosingReason,
  CollectedParcel,
  CollectionState,
  Contact,
  IdCard,
  VisitTime,
} from './collection.models';

/** A visit that the driver must do. */
export interface PlannedVisit extends VisitTime, IdCard {
  id: string;
  /** The half-day is over. */
  late: boolean;
  sender: Contact;
  collectionAddress: string;
  cityCode: string;
  destination: Omit<ShipmentAgency, 'agencyId'>;
  deliveryMode: DeliveryMode;
  moreThan20Kg: boolean;
}

export interface DriverCollections {
  planned: PlannedVisit[];
  toBringBack: CollectedParcel[];
  /** All the cash of the parcels to bring back, in MAD. */
  cash: number;
}

export interface CollectRequest {
  /** The driver compared the ID card. The backend refuses false. */
  idChecked: true;
  weightKg: number;
  /** The total of the quote. The backend refuses any other amount. */
  cashReceived: number;
}

export interface Collected extends Omit<Quote, 'distanceKm'> {
  trackingNumber: string;
  weightKg: number;
}

export const VISIT_FAILURES = [
  'NOBODY_HOME',
  'NO_ANSWER',
  'TOO_HEAVY',
  'SENDER_REFUSES',
  'ID_MISMATCH',
] as const;
export type VisitFailure = (typeof VISIT_FAILURES)[number];

/** What happens to the request after a failed visit. */
export interface FailedVisit {
  next: Exclude<CollectionState, 'COLLECTED'>;
  /** Null unless the request is closed. */
  closingReason: ClosingReason | null;
  missedVisits: number;
}
