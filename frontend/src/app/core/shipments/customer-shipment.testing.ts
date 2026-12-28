import {
  CustomerEvent,
  CustomerShipment,
  SentShipment,
  SentShipments,
} from './customer-shipment.models';
import { FailureReason } from './delivery.models';
import { ShipmentStatus } from './shipment.models';
import { FAKE_NUMBER, FAKE_QUOTE } from './shipment.testing';

/** A home delivery from Guéliz to Maârif. */
export function fakeCustomerShipment(
  status: ShipmentStatus,
  changes: Partial<CustomerShipment> = {},
): CustomerShipment {
  return {
    ...FAKE_QUOTE,
    trackingNumber: FAKE_NUMBER,
    status,
    recipient: { name: 'Hind Recipient', phone: '+212600000003', email: 'hind@example.com' },
    origin: { agencyName: 'Guéliz', cityCode: 'MAR' },
    destination: { agencyName: 'Maârif', cityCode: 'CAS' },
    deliveryMode: 'HOME',
    streetAddress: '12 rue des Tests',
    weightKg: 12,
    lastDayToCollect: null,
    goesToAgency: false,
    settlement: null,
    givenBackAt: null,
    createdAt: '2026-12-01T10:00:00Z',
    ...changes,
  };
}

/** One event a day from 1 December, each one after the previous. */
export function fakeHistory(
  ...statuses: (ShipmentStatus | [ShipmentStatus, FailureReason])[]
): CustomerEvent[] {
  return statuses.map((entry, index) => {
    const [newStatus, failureReason] = Array.isArray(entry) ? entry : [entry, null];
    const previous = statuses[index - 1];
    return {
      previousStatus: (Array.isArray(previous) ? previous[0] : previous) ?? null,
      newStatus,
      placeType: 'AGENCY',
      place: 'Guéliz',
      cityCode: 'MAR',
      failureReason,
      occurredAt: `2026-12-${String(index + 1).padStart(2, '0')}T10:00:00Z`,
    };
  });
}

export function fakeSent(
  status: ShipmentStatus,
  changes: Partial<SentShipment> = {},
): SentShipment {
  return {
    trackingNumber: FAKE_NUMBER,
    status,
    failureReason: null,
    recipientName: 'Hind Recipient',
    destination: { agencyName: 'Maârif', cityCode: 'CAS' },
    expectedDeliveryDate: '2026-12-26',
    statusChangedAt: '2026-12-20T10:00:00Z',
    givenBack: false,
    ...changes,
  };
}

export function fakeSentShipments(
  shipments: SentShipment[],
  changes: Partial<SentShipments> = {},
): SentShipments {
  return {
    shipments,
    totalElements: shipments.length,
    totalPages: 1,
    counts: { all: 9, onTheWay: 2, delivered: 4, returnedOrCanceled: 3 },
    toTakeBack: [],
    ...changes,
  };
}
