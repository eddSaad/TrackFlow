import {
  CustomerEvent,
  CustomerShipment,
} from '../../../../core/shipments/customer-shipment.models';
import { ShipmentStatus } from '../../../../core/shipments/shipment.models';
import { lastEvent } from '../last-event';

export type StepName =
  | 'collectedAtHome'
  | 'received'
  | 'onTheRoad'
  | 'arrived'
  | 'outForDelivery'
  | 'readyToCollect'
  | 'delivered'
  | 'refused'
  | 'notCollected'
  | 'comingBack'
  | 'canceled'
  | 'atYourAgency';

export interface ParcelStep {
  name: StepName;
  state: 'done' | 'current' | 'next';
  /** Null for a next step, and when the history does not say it. */
  at: string | null;
}

/** Status that dates each step. A return has no event of its own when nobody collected the parcel. */
const STATUS_OF_STEP: Record<StepName, ShipmentStatus> = {
  collectedAtHome: 'CREATED',
  received: 'RECEIVED_AT_AGENCY',
  onTheRoad: 'IN_TRANSIT',
  arrived: 'AT_DESTINATION_WAREHOUSE',
  outForDelivery: 'OUT_FOR_DELIVERY',
  readyToCollect: 'READY_TO_COLLECT',
  delivered: 'DELIVERED',
  refused: 'DELIVERY_FAILED',
  notCollected: 'RETURNING',
  comingBack: 'RETURNING',
  canceled: 'CANCELED',
  atYourAgency: 'RETURNED',
};

/** The way of a parcel, as its sender sees it. */
export function stepsOf(
  shipment: CustomerShipment,
  events: readonly CustomerEvent[],
): ParcelStep[] {
  const { names, current } = wayOf(shipment, events);
  // A step that is not on the way of this parcel counts as the first one.
  const position = Math.max(0, names.indexOf(current));
  return names.map((name, index) => ({
    name,
    state: index < position ? 'done' : index === position ? 'current' : 'next',
    at: index <= position ? dateOf(name, events) : null,
  }));
}

export function isRefused(
  { status, lastDayToCollect }: CustomerShipment,
  events: readonly CustomerEvent[],
): boolean {
  switch (status) {
    case 'DELIVERY_FAILED':
      return lastEvent(events, status)?.failureReason === 'REFUSED';
    case 'RETURNING':
    case 'RETURNED':
      // The parcel never waited at an agency: the recipient refused it at home.
      return lastDayToCollect === null;
    default:
      return false;
  }
}

/** At its origin agency, where it was canceled. After the warehouse, it must first come back. */
export function isCanceledAtAgency(events: readonly CustomerEvent[]): boolean {
  return lastEvent(events, 'CANCELED')?.previousStatus === 'RECEIVED_AT_AGENCY';
}

function wayOf(
  shipment: CustomerShipment,
  events: readonly CustomerEvent[],
): { names: StepName[]; current: StepName } {
  const { status, givenBackAt } = shipment;
  const first = firstStep(shipment, events);
  if (status === 'CANCELED') {
    const isAtAgency = givenBackAt !== null || isCanceledAtAgency(events);
    return {
      names: [first, 'canceled', 'atYourAgency'],
      current: isAtAgency ? 'atYourAgency' : 'canceled',
    };
  }
  const refused = isRefused(shipment, events);
  if (refused || status === 'RETURNING' || status === 'RETURNED') {
    return {
      names: [first, refused ? 'refused' : 'notCollected', 'comingBack', 'atYourAgency'],
      current:
        status === 'RETURNED' ? 'atYourAgency' : status === 'RETURNING' ? 'comingBack' : 'refused',
    };
  }
  return {
    names: [first, ...wayToRecipient(shipment)],
    current: currentToRecipient(shipment) ?? first,
  };
}

/** The history can be missing: the price also tells that a driver went to the sender. */
function firstStep(
  { status, price }: CustomerShipment,
  events: readonly CustomerEvent[],
): StepName {
  const firstStatus = events.at(0)?.newStatus ?? status;
  return firstStatus === 'CREATED' || price.homeCollection > 0 ? 'collectedAtHome' : 'received';
}

function wayToRecipient(shipment: CustomerShipment): StepName[] {
  const { origin, destination } = shipment;
  const trip: StepName[] = origin.cityCode === destination.cityCode ? [] : ['onTheRoad', 'arrived'];
  const last = isCollectedAtAgency(shipment) ? 'readyToCollect' : 'outForDelivery';
  return [...trip, last, 'delivered'];
}

function isCollectedAtAgency({ deliveryMode, goesToAgency }: CustomerShipment): boolean {
  return deliveryMode === 'AGENCY' || goesToAgency;
}

/** Null while the parcel is still at its first step. */
function currentToRecipient({ status, goesToAgency }: CustomerShipment): StepName | null {
  switch (status) {
    case 'IN_TRANSIT':
      return 'onTheRoad';
    case 'AT_DESTINATION_WAREHOUSE':
      return 'arrived';
    case 'OUT_FOR_DELIVERY':
      return 'outForDelivery';
    case 'DELIVERY_FAILED':
      return goesToAgency ? 'arrived' : 'outForDelivery';
    case 'READY_TO_COLLECT':
      return 'readyToCollect';
    case 'DELIVERED':
      return 'delivered';
    default:
      return null;
  }
}

function dateOf(name: StepName, events: readonly CustomerEvent[]): string | null {
  // The parcel arrives and is received once, whatever happens later.
  const event =
    name === 'received' || name === 'collectedAtHome'
      ? events.at(0)
      : name === 'arrived'
        ? events.find(({ newStatus }) => newStatus === STATUS_OF_STEP.arrived)
        : lastEvent(events, STATUS_OF_STEP[name]);
  return event?.occurredAt ?? null;
}
