import {
  DeliveryMode,
  IdType,
  Recipient,
  Sender,
  ShipmentAgency,
} from '../shipments/shipment.models';

export const HALF_DAYS = ['MORNING', 'AFTERNOON'] as const;
export type HalfDay = (typeof HALF_DAYS)[number];

/** When a driver goes to the home of the sender. */
export interface VisitTime {
  /** Such as "2026-12-28". */
  visitDay: string;
  halfDay: HalfDay;
}

export interface Contact {
  name: string;
  phone: string;
}

export type CollectionState = 'PLANNED' | 'TO_CALL_AGAIN' | 'COLLECTED' | 'CLOSED';

export type ClosingReason = 'CANCELED_BY_SENDER' | 'NOT_HOME' | 'SENDER_REFUSED' | 'ID_MISMATCH';

/** What a sender asked to the agency by phone. */
export interface Collection extends VisitTime {
  id: string;
  state: CollectionState;
  sender: Contact;
  collectionAddress: string;
  recipient: Contact;
  destination: Omit<ShipmentAgency, 'agencyId'>;
  deliveryMode: DeliveryMode;
  streetAddress: string | null;
  moreThan20Kg: boolean;
  /** Null while no driver has the visit. */
  driverName: string | null;
  missedVisits: number;
  /** Null unless the request is closed. */
  closingReason: ClosingReason | null;
  /** Null unless the parcel is collected. */
  trackingNumber: string | null;
  recordedByName: string;
  createdAt: string;
  finishedAt: string | null;
}

export interface AgencyCollections {
  planned: Collection[];
  toCallAgain: Collection[];
  finishedToday: Collection[];
}

export interface NewCollection extends VisitTime {
  /** The same request sent again returns the first collection, not a second one. */
  requestId: string;
  sender: Sender;
  collectionAddress: string;
  recipient: Recipient;
  destinationAgencyId: string;
  deliveryMode: DeliveryMode;
  streetAddress: string | null;
  moreThan20Kg: boolean;
}

/** A parcel that the driver has, with the cash that its sender paid. */
export interface CollectedParcel extends VisitTime {
  trackingNumber: string;
  weightKg: number;
  /** In MAD. */
  cash: number;
  collectedAt: string;
}

/** The ID card that the driver compares at the door. */
export interface IdCard {
  idType: IdType;
  idNumber: string;
}
