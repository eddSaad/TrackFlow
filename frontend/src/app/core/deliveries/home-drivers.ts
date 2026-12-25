import { Driver } from '../staff/staff.models';

/** Maximum weight of a parcel for the drivers who deliver at home, in kg. The backend checks it again. */
export const MAX_WEIGHT_KG = { MOTORBIKE: 20, VAN: 100 };
export type HomeDriverType = keyof typeof MAX_WEIGHT_KG;

export function deliversAtHome({ driverType }: Driver): boolean {
  return driverType in MAX_WEIGHT_KG;
}

/** The types of driver who cannot take a parcel of this weight. */
export function typesTooSmallFor(weightKg: number): HomeDriverType[] {
  const types = Object.keys(MAX_WEIGHT_KG) as HomeDriverType[];
  return types.filter((type) => weightKg > MAX_WEIGHT_KG[type]);
}
