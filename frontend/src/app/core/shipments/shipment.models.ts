import { DeliveryTry, FailureReason } from './delivery.models';
import { Settlement } from './settlement';

export const SHIPMENT_STATUSES = [
  'CREATED',
  'RECEIVED_AT_AGENCY',
  'AT_ORIGIN_WAREHOUSE',
  'IN_TRANSIT',
  'AT_DESTINATION_WAREHOUSE',
  'OUT_FOR_DELIVERY',
  'DELIVERY_FAILED',
  'READY_TO_COLLECT',
  'DELIVERED',
  'RETURNING',
  'RETURNED',
  'CANCELED',
] as const;
export type ShipmentStatus = (typeof SHIPMENT_STATUSES)[number];

export const ID_TYPES = ['CIN', 'PASSPORT'] as const;
export type IdType = (typeof ID_TYPES)[number];

export const DELIVERY_MODES = ['AGENCY', 'HOME'] as const;
export type DeliveryMode = (typeof DELIVERY_MODES)[number];

export type AgentAction = 'CANCEL' | 'HAND_OVER' | 'SEND_BACK' | 'GIVE_BACK' | 'ADD_CALL';

/** In MAD. */
export interface Price {
  base: number;
  distance: number;
  extraWeight: number;
  homeDelivery: number;
  /** 0 when the sender brought the parcel to the agency. */
  homeCollection: number;
  total: number;
}

export interface QuoteRequest {
  destinationAgencyId: string;
  deliveryMode: DeliveryMode;
  weightKg: number;
  /** A driver goes to the home of the sender. */
  collectedAtHome?: boolean;
}

export interface Quote {
  distanceKm: number;
  price: Price;
  expectedDeliveryDate: string;
}

export interface Sender {
  idType: IdType;
  idNumber: string;
  firstName: string;
  lastName: string;
  phone: string;
  email: string | null;
}

export interface Recipient {
  name: string;
  phone: string;
  email: string | null;
}

export interface ShipmentAgency {
  agencyId: string;
  agencyName: string;
  cityCode: string;
}

export interface Shipment extends Quote {
  trackingNumber: string;
  status: ShipmentStatus;
  customerId: string;
  senderName: string;
  senderPhone: string;
  recipient: Recipient;
  origin: ShipmentAgency;
  destination: ShipmentAgency;
  deliveryMode: DeliveryMode;
  /** Null when the recipient collects the parcel at the agency. */
  streetAddress: string | null;
  /** The last driver did not find the address: the dispatcher must correct it. */
  addressToCorrect: boolean;
  /** A home delivery that the recipient will finally collect at the agency. */
  goesToAgency: boolean;
  weightKg: number;
  /** Null until the parcel is ready to collect. */
  lastDayToCollect: string | null;
  /** Null until the sender takes back a returned or canceled parcel. */
  givenBackAt: string | null;
  /** What the sender would get back now. Null when the shipment cannot be canceled. */
  cancelRefund: number | null;
  /** Null until the parcel must go back to its sender. */
  settlement: Settlement | null;
  createdAt: string;
  updatedAt: string;
  allowedActions: AgentAction[];
  /** Tries of a home delivery, oldest first. */
  tries: DeliveryTry[];
}

export interface NewShipment extends QuoteRequest {
  /** The same request sent again returns the first shipment, not a second one. */
  requestId: string;
  sender: Sender;
  recipient: Recipient;
  streetAddress: string | null;
  /** The total of the quote. The backend refuses any other amount. */
  cashReceived: number;
}

export interface CreationResult {
  shipment: Shipment;
  /** True when an earlier try of the same request had already saved the shipment. */
  alreadyRegistered: boolean;
}

export type PlaceType = 'AGENCY' | 'WAREHOUSE' | 'ROAD' | 'HOME';

export interface TrackingEvent {
  previousStatus: ShipmentStatus | null;
  newStatus: ShipmentStatus;
  placeType: PlaceType;
  /** Name of the agency. Null for the other places. */
  place: string | null;
  /** For the road, the city where the parcel goes. */
  cityCode: string;
  changedByName: string;
  /** Null unless a home delivery failed. */
  failureReason: FailureReason | null;
  occurredAt: string;
}
