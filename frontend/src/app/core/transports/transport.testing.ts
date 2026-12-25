import { Desk, DeskParcel } from './desk.models';
import { TripParcel } from './parcel.models';
import { Arrival, ArrivingParcel, Round, Trip } from './transport.models';

export function fakeTripParcel(
  trackingNumber: string,
  changes: Partial<TripParcel> = {},
): TripParcel {
  return {
    trackingNumber,
    weightKg: 3,
    reason: 'DELIVERY',
    deliveryMode: 'AGENCY',
    target: { agencyName: 'Maârif', cityCode: 'CAS' },
    ...changes,
  };
}

export function fakeDeskParcel(
  trackingNumber: string,
  changes: Partial<DeskParcel> = {},
): DeskParcel {
  return {
    ...fakeTripParcel(trackingNumber),
    person: { name: 'Omar Client', phone: '+212600000002' },
    ...changes,
  };
}

export function fakeDesk(changes: Partial<Desk> = {}): Desk {
  return { toSend: [], arriving: [], ready: [], giveBack: [], rounds: [], ...changes };
}

export function fakeRound(time: string, changes: Partial<Round> = {}): Round {
  return { id: null, time, state: 'TO_PREPARE', driver: null, agencies: [], ...changes };
}

export function fakeTrip(changes: Partial<Trip> = {}): Trip {
  return {
    id: 'trip-1',
    destinationCityCode: 'CAS',
    state: 'ON_ROAD',
    departure: '2026-12-24T19:00:00Z',
    driver: { id: 'driver-1', name: 'Tarik Truck' },
    parcels: [],
    ...changes,
  };
}

/** Picked up at Guéliz, for Casablanca. */
export function fakeArriving(
  trackingNumber: string,
  changes: Partial<ArrivingParcel> = {},
): ArrivingParcel {
  return {
    trackingNumber,
    weightKg: 3,
    direction: 'FROM_AGENCY',
    agencyName: 'Guéliz',
    missing: false,
    nextStep: { type: 'TRIP', cityCode: 'CAS', agencyName: 'Maârif' },
    ...changes,
  };
}

export function fakeArrival(changes: Partial<Arrival> = {}): Arrival {
  return {
    id: 'round-1',
    type: 'ROUND',
    state: 'ON_ROAD',
    startCityCode: 'MAR',
    departure: '2026-12-24T11:05:00Z',
    scheduledAt: '2026-12-24T12:00:00',
    driver: { id: 'driver-1', name: 'Vera Van' },
    parcels: [],
    ...changes,
  };
}
