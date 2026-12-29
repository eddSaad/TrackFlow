import { TransportDriver } from '../transports/transport.models';
import { CollectedParcel, Contact, VisitTime } from './collection.models';

/** A visit to give to a driver, or that a driver already has. */
export interface DispatchVisit extends VisitTime {
  id: string;
  /** The half-day is over. */
  late: boolean;
  sender: Contact;
  collectionAddress: string;
  agencyName: string;
  moreThan20Kg: boolean;
  missedVisits: number;
  driver: TransportDriver | null;
}

/** What a driver must give to the dispatcher. */
export interface DriverReceipt {
  driver: TransportDriver;
  parcels: CollectedParcel[];
  /** In MAD. */
  totalCash: number;
}

export interface DispatchCollections {
  toGive: DispatchVisit[];
  withDriver: DispatchVisit[];
  toReceive: DriverReceipt[];
}

export interface GivenVisits {
  driverId: string;
  collectionIds: string[];
}

export interface ReceivedParcels {
  driverId: string;
  trackingNumbers: string[];
  /** The amount that the dispatcher counted. The backend refuses any other amount. */
  cashReceived: number;
}
