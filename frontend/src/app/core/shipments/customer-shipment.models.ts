import { FailureReason } from './delivery.models';
import { Settlement } from './settlement';
import {
  DeliveryMode,
  Price,
  Recipient,
  ShipmentAgency,
  ShipmentStatus,
  TrackingEvent,
} from './shipment.models';

export const SHIPMENT_GROUPS = ['ALL', 'ON_THE_WAY', 'DELIVERED', 'RETURNED_OR_CANCELED'] as const;
export type ShipmentGroup = (typeof SHIPMENT_GROUPS)[number];

export type AgencyPlace = Omit<ShipmentAgency, 'agencyId'>;

export interface SentShipment {
  trackingNumber: string;
  status: ShipmentStatus;
  /** Null when the status is not DELIVERY_FAILED. */
  failureReason: FailureReason | null;
  recipientName: string;
  destination: AgencyPlace;
  expectedDeliveryDate: string;
  statusChangedAt: string;
  /** The sender took back the returned or canceled parcel. */
  givenBack: boolean;
}

/** A parcel that waits for its sender at the agency where it was sent. */
export interface ParcelToTakeBack {
  trackingNumber: string;
  agency: AgencyPlace;
  settlement: Settlement;
}

export interface SentShipments {
  shipments: SentShipment[];
  totalElements: number;
  totalPages: number;
  /** Of all the pages, whatever the group is. */
  counts: { all: number; onTheWay: number; delivered: number; returnedOrCanceled: number };
  toTakeBack: ParcelToTakeBack[];
}

export interface CustomerShipment {
  trackingNumber: string;
  status: ShipmentStatus;
  recipient: Recipient;
  origin: AgencyPlace;
  destination: AgencyPlace;
  deliveryMode: DeliveryMode;
  /** Null when the recipient collects the parcel at the agency. */
  streetAddress: string | null;
  weightKg: number;
  distanceKm: number;
  price: Price;
  expectedDeliveryDate: string;
  /** Null until the parcel is ready to collect. It stays after that. */
  lastDayToCollect: string | null;
  /** A home delivery that the recipient will finally collect at the agency. */
  goesToAgency: boolean;
  /** Null until the parcel must go back to its sender. */
  settlement: Settlement | null;
  givenBackAt: string | null;
  createdAt: string;
}

/** The customers do not see the names of the employees. */
export type CustomerEvent = Omit<TrackingEvent, 'changedByName'>;
