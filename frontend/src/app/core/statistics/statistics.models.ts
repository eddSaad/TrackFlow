export interface ParcelNumbers {
  newParcels: number;
  delivered: number;
  /** Home deliveries that a driver really tried. */
  homeTries: number;
  /** Tries that ended with a delivery. */
  homeDeliveries: number;
  /** Null without any delivery. */
  averageDeliveryHours: number | null;
}

export interface CityNumbers extends ParcelNumbers {
  cityCode: string;
}

export interface DayNumber {
  day: string;
  newParcels: number;
}

/** Parcels of a period. Every day is there, but only the cities with at least one number. */
export interface ParcelStatistics {
  total: ParcelNumbers;
  days: DayNumber[];
  cities: CityNumbers[];
}

/** Cash in MAD: the total is what was received minus what was given back. */
export interface AgencyCash {
  agencyId: string;
  total: number;
}

export interface CashStatistics {
  total: number;
  agencies: AgencyCash[];
}

/** Two days such as "2026-12-17", both included. */
export interface Period {
  from: string;
  to: string;
}
