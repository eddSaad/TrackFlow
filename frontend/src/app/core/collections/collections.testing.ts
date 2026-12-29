import { FAKE_NUMBER, FAKE_QUOTE } from '../shipments/shipment.testing';
import { AgencyCollections, CollectedParcel, Collection } from './collection.models';
import { DispatchCollections, DispatchVisit, DriverReceipt } from './dispatch-collection.models';
import { Collected, DriverCollections, PlannedVisit } from './driver-collection.models';

const SENDER = { name: 'Omar Client', phone: '+212600000002' };
// A Monday, in a long time.
const VISIT = { visitDay: '2099-12-28', halfDay: 'MORNING' } as const;
const ADDRESS = '5 rue de la Collecte';

export function fakeCollection(id: string, changes: Partial<Collection> = {}): Collection {
  return {
    ...VISIT,
    id,
    state: 'PLANNED',
    sender: SENDER,
    collectionAddress: ADDRESS,
    recipient: { name: 'Hind Recipient', phone: '+212600000003' },
    destination: { agencyName: 'Maârif', cityCode: 'CAS' },
    deliveryMode: 'AGENCY',
    streetAddress: null,
    moreThan20Kg: false,
    driverName: null,
    missedVisits: 0,
    closingReason: null,
    trackingNumber: null,
    recordedByName: 'Sara Agent',
    createdAt: '2026-12-24T14:05:00Z',
    finishedAt: null,
    ...changes,
  };
}

export function fakeAgencyCollections(changes: Partial<AgencyCollections> = {}): AgencyCollections {
  return { planned: [], toCallAgain: [], finishedToday: [], ...changes };
}

export function fakeCollectedParcel(
  trackingNumber: string,
  changes: Partial<CollectedParcel> = {},
): CollectedParcel {
  return {
    ...VISIT,
    trackingNumber,
    weightKg: 3,
    cash: 55,
    collectedAt: '2026-12-24T10:05:00Z',
    ...changes,
  };
}

export function fakeDispatchVisit(id: string, changes: Partial<DispatchVisit> = {}): DispatchVisit {
  return {
    ...VISIT,
    id,
    late: false,
    sender: SENDER,
    collectionAddress: ADDRESS,
    agencyName: 'Guéliz',
    moreThan20Kg: false,
    missedVisits: 0,
    driver: null,
    ...changes,
  };
}

export function fakeReceipt(
  parcels: CollectedParcel[],
  driver = { id: 'moto-1', name: 'Mounir Moto' },
): DriverReceipt {
  return { driver, parcels, totalCash: parcels.reduce((total, { cash }) => total + cash, 0) };
}

export function fakeDispatchCollections(
  changes: Partial<DispatchCollections> = {},
): DispatchCollections {
  return { toGive: [], withDriver: [], toReceive: [], ...changes };
}

export function fakePlannedVisit(id: string, changes: Partial<PlannedVisit> = {}): PlannedVisit {
  return {
    ...VISIT,
    id,
    late: false,
    sender: SENDER,
    idType: 'CIN',
    idNumber: 'CL200001',
    collectionAddress: ADDRESS,
    cityCode: 'MAR',
    destination: { agencyName: 'Maârif', cityCode: 'CAS' },
    deliveryMode: 'AGENCY',
    moreThan20Kg: false,
    ...changes,
  };
}

export function fakeDriverCollections(changes: Partial<DriverCollections> = {}): DriverCollections {
  return { planned: [], toBringBack: [], cash: 0, ...changes };
}

export function fakeCollected(changes: Partial<Collected> = {}): Collected {
  const { price, expectedDeliveryDate } = FAKE_QUOTE;
  return { trackingNumber: FAKE_NUMBER, weightKg: 12, price, expectedDeliveryDate, ...changes };
}
