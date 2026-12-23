import { ShipmentStatus } from './shipment.models';

/** Copy of the rules in the backend (ShipmentStatus.java). An empty list means a final status. */
export const NEXT_STATUSES: Record<ShipmentStatus, readonly ShipmentStatus[]> = {
  CREATED: ['PICKED_UP', 'CANCELED'],
  PICKED_UP: ['IN_TRANSIT', 'FAILED'],
  IN_TRANSIT: ['OUT_FOR_DELIVERY', 'FAILED'],
  OUT_FOR_DELIVERY: ['DELIVERED', 'FAILED'],
  FAILED: ['OUT_FOR_DELIVERY', 'RETURNED'],
  DELIVERED: [],
  CANCELED: [],
  RETURNED: [],
};
