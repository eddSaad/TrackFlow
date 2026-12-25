import {
  DriverDeliveries,
  DriverStop,
  DriverTransport,
  FailedParcel,
  ParcelToDeliver,
  ParcelToTake,
} from './driver.models';

export function fakeToTake(
  trackingNumber: string,
  changes: Partial<ParcelToTake> = {},
): ParcelToTake {
  return { trackingNumber, weightKg: 3, streetAddress: '12 rue des Tests', ...changes };
}

export function fakeToDeliver(
  trackingNumber: string,
  changes: Partial<ParcelToDeliver> = {},
): ParcelToDeliver {
  return {
    ...fakeToTake(trackingNumber),
    recipient: { name: 'Hind Recipient', phone: '06 12 34 56 78' },
    cityCode: 'MAR',
    tryNumber: 1,
    ...changes,
  };
}

export function fakeFailed(
  trackingNumber: string,
  changes: Partial<FailedParcel> = {},
): FailedParcel {
  return { trackingNumber, weightKg: 3, reason: 'ABSENT', next: 'TRY_AGAIN', ...changes };
}

export function fakeDeliveries(changes: Partial<DriverDeliveries> = {}): DriverDeliveries {
  return { toTake: [], toDeliver: [], toBringBack: [], ...changes };
}

export function fakeStop(changes: Partial<DriverStop> = {}): DriverStop {
  return {
    agencyId: 'agency-1',
    agencyName: 'Guéliz',
    toLeave: [],
    left: [],
    toPickUp: [],
    taken: [],
    ...changes,
  };
}

export function fakeTransport(changes: Partial<DriverTransport> = {}): DriverTransport {
  return {
    type: 'ROUND',
    departure: '2026-12-24T11:05:00Z',
    scheduledAt: '2026-12-24T12:00:00',
    agencies: [],
    destinationCityCode: null,
    parcels: [],
    ...changes,
  };
}
