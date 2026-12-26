import { Settlement } from '../shipments/settlement';
import { TripParcel } from './parcel.models';

/** The recipient when he collects the parcel, or else the sender. */
export interface DeskParcel extends TripParcel {
  person: { name: string; phone: string };
}

export interface ArrivingParcel extends DeskParcel {
  /** The driver came back without the parcel, and the agency did not confirm it. */
  missing: boolean;
}

export interface ReadyParcel extends DeskParcel {
  lastDayToCollect: string;
  calls: number;
}

export interface ReturnedParcel extends DeskParcel {
  settlement: Settlement;
}

/** A round of the city that is on the road. The time is such as "12:00". */
export interface DeskRound {
  id: string;
  time: string;
  driverName: string;
}

export interface Desk {
  toSend: DeskParcel[];
  arriving: ArrivingParcel[];
  ready: ReadyParcel[];
  giveBack: ReturnedParcel[];
  rounds: DeskRound[];
}
