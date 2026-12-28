import {
  CustomerEvent,
  CustomerShipment,
} from '../../../../core/shipments/customer-shipment.models';
import { isCanceledAtAgency, isRefused } from '../parcel-steps/steps-of';

export type NoticeName = 'refused' | 'failed' | 'goesToAgency' | 'takeBack' | 'comesBackFirst';

/** What the sender must know or do now. Null when there is nothing special. */
export function noticeOf(
  shipment: CustomerShipment,
  events: readonly CustomerEvent[],
): NoticeName | null {
  if (shipment.givenBackAt) {
    return null;
  }
  switch (shipment.status) {
    case 'RETURNED':
      return 'takeBack';
    case 'CANCELED':
      if (events.length === 0) {
        return null; // only the history knows where it was canceled
      }
      return isCanceledAtAgency(events) ? 'takeBack' : 'comesBackFirst';
    case 'RETURNING':
    case 'DELIVERED':
      return null;
    case 'DELIVERY_FAILED':
      if (isRefused(shipment, events)) {
        return 'refused';
      }
      return shipment.goesToAgency ? 'goesToAgency' : 'failed';
    default:
      return shipment.goesToAgency ? 'goesToAgency' : null;
  }
}
