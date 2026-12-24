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

/** Only to explain why there is nothing to do: the actions come from the backend. */
export const FINAL_STATUSES: readonly ShipmentStatus[] = ['DELIVERED', 'RETURNED', 'CANCELED'];

export const ID_TYPES = ['CIN', 'PASSPORT'] as const;
export type IdType = (typeof ID_TYPES)[number];

export const DELIVERY_MODES = ['AGENCY', 'HOME'] as const;
export type DeliveryMode = (typeof DELIVERY_MODES)[number];

export type AgentAction = 'CANCEL';

/** In MAD. */
export interface Price {
  base: number;
  distance: number;
  extraWeight: number;
  homeDelivery: number;
  total: number;
}

export interface QuoteRequest {
  destinationAgencyId: string;
  deliveryMode: DeliveryMode;
  weightKg: number;
}

export interface Quote {
  distanceKm: number;
  price: Price;
  expectedDeliveryDate: string;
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
  weightKg: number;
  createdAt: string;
  updatedAt: string;
  allowedActions: AgentAction[];
}

export interface NewShipment extends QuoteRequest {
  /** The same request sent again returns the first shipment, not a second one. */
  requestId: string;
  sender: {
    idType: IdType;
    idNumber: string;
    firstName: string;
    lastName: string;
    phone: string;
    email: string | null;
  };
  recipient: Recipient;
  streetAddress: string | null;
}

export interface CreationResult {
  shipment: Shipment;
  /** True when an earlier try of the same request had already saved the shipment. */
  alreadyRegistered: boolean;
}

export interface TrackingEvent {
  previousStatus: ShipmentStatus | null;
  newStatus: ShipmentStatus;
  place: string;
  cityCode: string;
  changedByName: string;
  occurredAt: string;
}
