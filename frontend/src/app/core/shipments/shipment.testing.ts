import { Shipment, ShipmentStatus, TrackingEvent } from './shipment.models';

export const FAKE_NUMBER = 'TF-20261222-4B5D240A';

export function fakeShipment(status: ShipmentStatus = 'CREATED'): Shipment {
  return {
    trackingNumber: FAKE_NUMBER,
    originAddress: 'Marrakech',
    destinationAddress: 'Casablanca',
    pickupDate: '2026-12-23',
    estimatedDeliveryDate: '2027-01-06',
    status,
    weightKg: 2.5,
    createdAt: '2026-12-22T14:05:00Z',
    updatedAt: '2026-12-22T14:05:00Z',
    customerId: 'customer-1',
  };
}

export function fakeEvent(
  newStatus: ShipmentStatus,
  previousStatus: ShipmentStatus | null = null,
): TrackingEvent {
  const occurredAt = previousStatus ? '2026-12-22T17:42:00Z' : '2026-12-22T14:05:00Z';
  return { trackingNumber: FAKE_NUMBER, previousStatus, newStatus, occurredAt };
}
