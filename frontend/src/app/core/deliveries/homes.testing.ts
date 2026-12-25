import { HomeParcel, HomeReturns, Homes, ReturnedParcel } from './homes.models';

/** Expected in a long time, and never tried. */
export function fakeHome(trackingNumber: string, changes: Partial<HomeParcel> = {}): HomeParcel {
  return {
    trackingNumber,
    weightKg: 3,
    recipient: { name: 'Hind Recipient', phone: '+212600000003' },
    streetAddress: '12 rue des Tests',
    expectedDeliveryDate: '2099-12-28',
    failedTries: 0,
    lastFailureReason: null,
    addressToCorrect: false,
    driver: null,
    ...changes,
  };
}

export function fakeHomes(changes: Partial<Homes> = {}): Homes {
  return { toGive: [], given: [], out: [], ...changes };
}

export function fakeReturned(
  trackingNumber: string,
  changes: Partial<ReturnedParcel> = {},
): ReturnedParcel {
  return {
    trackingNumber,
    weightKg: 3,
    reason: 'ABSENT',
    failedTries: 1,
    nextStep: { type: 'HOME_DELIVERY', cityCode: 'MAR', agencyName: 'Guéliz' },
    ...changes,
  };
}

export function fakeReturns(parcels: ReturnedParcel[]): HomeReturns {
  return { driver: { id: 'moto-1', name: 'Mounir Moto' }, parcels };
}
