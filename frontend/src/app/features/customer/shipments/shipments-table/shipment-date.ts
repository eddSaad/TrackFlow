import { SentShipment } from '../../../../core/shipments/customer-shipment.models';
import { ShipmentStatus } from '../../../../core/shipments/shipment.models';

/** What the date column says about a shipment. */
export type ShipmentDate = 'expected' | 'newTry' | 'status' | 'takenBack';

const MOVING: readonly ShipmentStatus[] = [
  'CREATED',
  'RECEIVED_AT_AGENCY',
  'AT_ORIGIN_WAREHOUSE',
  'IN_TRANSIT',
  'AT_DESTINATION_WAREHOUSE',
  'OUT_FOR_DELIVERY',
];

export function shipmentDate({ status, givenBack }: SentShipment): ShipmentDate {
  if (givenBack) {
    return 'takenBack';
  }
  if (status === 'DELIVERY_FAILED') {
    return 'newTry';
  }
  return MOVING.includes(status) ? 'expected' : 'status';
}
