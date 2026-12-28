import { CustomerEvent } from '../../../core/shipments/customer-shipment.models';
import { ShipmentStatus } from '../../../core/shipments/shipment.models';

/** Last time that the parcel got this status. Undefined while the history has not arrived. */
export function lastEvent(
  events: readonly CustomerEvent[],
  status: ShipmentStatus,
): CustomerEvent | undefined {
  return events.filter(({ newStatus }) => newStatus === status).at(-1);
}
