import {
  CustomerEvent,
  CustomerShipment,
} from '../../../../core/shipments/customer-shipment.models';
import { lastEvent } from '../last-event';
import { isRefused } from '../parcel-steps/steps-of';

/** The most useful information of the moment. Its label is a key under "customer.band". */
export type BandFact =
  | { label: 'expected' | 'newTry' | 'lastDay'; day: string }
  | { label: 'takenBackOn' | 'deliveredOn'; instant: string }
  | { label: 'REFUND' | 'RETURN_FEE'; amount: number };

export function bandFact(
  shipment: CustomerShipment,
  events: readonly CustomerEvent[],
): BandFact | null {
  const { status, settlement, givenBackAt, lastDayToCollect, expectedDeliveryDate } = shipment;
  if (givenBackAt) {
    return { label: 'takenBackOn', instant: givenBackAt };
  }
  if (settlement) {
    return { label: settlement.type, amount: settlement.amount };
  }
  if (status === 'DELIVERED') {
    const instant = lastEvent(events, status)?.occurredAt;
    return instant ? { label: 'deliveredOn', instant } : null;
  }
  if (status === 'READY_TO_COLLECT' && lastDayToCollect) {
    return { label: 'lastDay', day: lastDayToCollect };
  }
  if (isRefused(shipment, events)) {
    return null; // nobody waits for it anymore
  }
  const isNewTry = status === 'DELIVERY_FAILED' && !shipment.goesToAgency;
  return { label: isNewTry ? 'newTry' : 'expected', day: expectedDeliveryDate };
}
