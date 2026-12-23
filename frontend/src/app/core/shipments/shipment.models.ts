export const SHIPMENT_STATUSES = [
  'CREATED',
  'PICKED_UP',
  'IN_TRANSIT',
  'OUT_FOR_DELIVERY',
  'DELIVERED',
  'FAILED',
  'CANCELED',
  'RETURNED',
] as const;
export type ShipmentStatus = (typeof SHIPMENT_STATUSES)[number];

export const ID_TYPES = ['CIN', 'PASSPORT'] as const;
export type IdType = (typeof ID_TYPES)[number];

export interface Shipment {
  trackingNumber: string;
  originAddress: string;
  destinationAddress: string;
  pickupDate: string;
  estimatedDeliveryDate: string;
  status: ShipmentStatus;
  weightKg: number;
  createdAt: string;
  updatedAt: string;
  customerId: string;
}

export interface NewShipment {
  originAddress: string;
  destinationAddress: string;
  pickupDate: string;
  weightKg: number;
  customerDTO: {
    idType: IdType;
    idNumber: string;
    firstName: string;
    lastName: string;
    phone: string;
    email: string | null;
  };
}

export interface TrackingEvent {
  trackingNumber: string;
  previousStatus: ShipmentStatus | null;
  newStatus: ShipmentStatus;
  occurredAt: string;
}
