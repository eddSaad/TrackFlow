import { Agency } from '../../../core/network/network.models';
import { AgencyCash, CityNumbers, ParcelNumbers } from '../../../core/statistics/statistics.models';

/** Line of the cash whose agency is not known, so that the lines always add up to the total. */
export const OTHER = null;
export type CityCode = string | typeof OTHER;

export interface CityLine {
  city: CityCode;
  /** Null when they could not be loaded. */
  parcels: ParcelNumbers | null;
  /** In MAD, null when it is not loaded. */
  cash: number | null;
}

const NO_PARCELS: ParcelNumbers = {
  newParcels: 0,
  delivered: 0,
  homeTries: 0,
  homeDeliveries: 0,
  averageDeliveryHours: null,
};

/** Added in cents, because the sum of decimal numbers is not exact. */
export function cashByCity(
  cash: readonly AgencyCash[],
  agencies: readonly Agency[],
): Map<CityCode, number> {
  const cityOf = new Map(agencies.map(({ id, cityCode }) => [id, cityCode]));
  const cents = new Map<CityCode, number>();
  for (const { agencyId, total } of cash) {
    const city = cityOf.get(agencyId) ?? OTHER;
    cents.set(city, (cents.get(city) ?? 0) + Math.round(total * 100));
  }
  return new Map([...cents].map(([city, total]) => [city, total / 100]));
}

/** One line for each city with parcels or cash: the most new parcels first, then by name, "Other" at the end. */
export function toCityLines(
  cities: readonly CityNumbers[] | undefined,
  cash: ReadonlyMap<CityCode, number> | undefined,
  compareNames: (a: string, b: string) => number,
): CityLine[] {
  const parcels = new Map<CityCode, ParcelNumbers>(cities?.map((city) => [city.cityCode, city]));
  const codes = new Set<CityCode>([...parcels.keys(), ...(cash?.keys() ?? [])]);
  return [...codes]
    .map((city) => ({
      city,
      parcels: cities ? (parcels.get(city) ?? NO_PARCELS) : null,
      cash: cash ? (cash.get(city) ?? 0) : null,
    }))
    .sort((a, b) => {
      if (a.city === OTHER || b.city === OTHER) {
        return a.city === OTHER ? 1 : -1;
      }
      const difference = (b.parcels?.newParcels ?? 0) - (a.parcels?.newParcels ?? 0);
      return difference || compareNames(a.city, b.city);
    });
}
