import { Call } from './call.models';
import { Settlement } from './settlement';
import { Quote, Shipment, ShipmentStatus, TrackingEvent } from './shipment.models';

export const FAKE_NUMBER = 'TF-20261224-4B5D240A';

export const FAKE_QUOTE: Quote = {
  distanceKm: 285,
  price: {
    base: 25,
    distance: 10,
    extraWeight: 21,
    homeDelivery: 20,
    homeCollection: 0,
    total: 76,
  },
  expectedDeliveryDate: '2026-12-28',
};

export const REFUND: Settlement = { type: 'REFUND', amount: 27 };
export const RETURN_FEE: Settlement = { type: 'RETURN_FEE', amount: 35 };

/** From Guéliz to Maârif. Only a shipment that is still at the agency can be canceled. */
export function fakeShipment(
  status: ShipmentStatus = 'RECEIVED_AT_AGENCY',
  changes: Partial<Shipment> = {},
): Shipment {
  return {
    ...FAKE_QUOTE,
    trackingNumber: FAKE_NUMBER,
    status,
    customerId: 'customer-1',
    senderName: 'Omar Client',
    senderPhone: '+212600000002',
    recipient: { name: 'Hind Recipient', phone: '+212600000003', email: 'hind@example.com' },
    origin: { agencyId: 'agency-1', agencyName: 'Guéliz', cityCode: 'MAR' },
    destination: { agencyId: 'agency-2', agencyName: 'Maârif', cityCode: 'CAS' },
    deliveryMode: 'HOME',
    streetAddress: '12 rue des Tests',
    addressToCorrect: false,
    goesToAgency: false,
    weightKg: 12,
    lastDayToCollect: null,
    givenBackAt: null,
    cancelRefund: status === 'RECEIVED_AT_AGENCY' ? FAKE_QUOTE.price.total : null,
    settlement: null,
    createdAt: '2026-12-24T14:05:00Z',
    updatedAt: '2026-12-24T14:05:00Z',
    allowedActions: status === 'RECEIVED_AT_AGENCY' ? ['CANCEL'] : [],
    tries: [],
    ...changes,
  };
}

export function fakeEvent(
  newStatus: ShipmentStatus,
  previousStatus: ShipmentStatus | null = null,
): TrackingEvent {
  return {
    previousStatus,
    newStatus,
    placeType: 'AGENCY',
    place: 'Guéliz',
    cityCode: 'MAR',
    changedByName: 'Sara Agent',
    failureReason: null,
    occurredAt: previousStatus ? '2026-12-24T17:42:00Z' : '2026-12-24T14:05:00Z',
  };
}

export function fakeCall(changes: Partial<Call> = {}): Call {
  return {
    result: 'NO_ANSWER',
    note: null,
    agentName: 'Nadia Agent',
    calledAt: '2026-12-25T09:30:00Z',
    ...changes,
  };
}
