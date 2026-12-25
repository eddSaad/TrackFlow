import { Parcel, TripParcel } from './parcel.models';

export type TransportState = 'TO_PREPARE' | 'ON_ROAD' | 'BACK';

export interface TransportDriver {
  id: string;
  name: string;
}

export interface AgencyStop {
  agencyId: string;
  agencyName: string;
  toBring: Parcel[];
  toPickUp: Parcel[];
}

/** A planned round has no id and no driver before it starts. The time is such as "12:00". */
export interface Round {
  id: string | null;
  time: string;
  state: TransportState;
  driver: TransportDriver | null;
  agencies: AgencyStop[];
}

export interface NewRound {
  time: string;
  driverId: string;
}

/** Parcels that wait for a trip to a city. */
export interface Destination {
  cityCode: string;
  distanceKm: number;
  parcels: TripParcel[];
}

export interface Trip {
  id: string;
  destinationCityCode: string;
  state: TransportState;
  departure: string;
  driver: TransportDriver;
  parcels: TripParcel[];
}

export interface Trips {
  destinations: Destination[];
  trips: Trip[];
}

export interface NewTrip {
  destinationCityCode: string;
  driverId: string;
  trackingNumbers: string[];
}

export type NextStepType =
  'TO_WAREHOUSE' | 'TRIP' | 'ROUND' | 'HOME_DELIVERY' | 'COLLECT' | 'GIVE_BACK' | 'NONE';

/** The city and the agency are null when there is no step. */
export interface NextStep {
  type: NextStepType;
  cityCode: string | null;
  agencyName: string | null;
}

export interface ArrivingParcel {
  trackingNumber: string;
  weightKg: number;
  /** TO_AGENCY: the driver had to leave it at the agency, and the agency has not confirmed it. */
  direction: 'TO_AGENCY' | 'FROM_AGENCY' | 'TO_CITY';
  /** Null for a trip. */
  agencyName: string | null;
  missing: boolean;
  nextStep: NextStep;
}

/** A transport with the parcels that must still be confirmed at the warehouse. */
export interface Arrival {
  id: string;
  type: 'ROUND' | 'TRIP';
  state: TransportState;
  startCityCode: string;
  departure: string;
  /** Time of a round, in the time of the agencies: "2026-12-25T12:00:00". Null for a trip. */
  scheduledAt: string | null;
  driver: TransportDriver;
  parcels: ArrivingParcel[];
}
