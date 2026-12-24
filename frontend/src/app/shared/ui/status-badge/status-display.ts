import { ShipmentStatus } from '../../../core/shipments/shipment.models';
import { BadgeTone } from '../badge/badge';
import { IconName } from '../icon/icons';

export const STATUS_DISPLAY: Record<ShipmentStatus, { icon: IconName; tone: BadgeTone }> = {
  CREATED: { icon: 'pickup', tone: 'info' },
  RECEIVED_AT_AGENCY: { icon: 'box', tone: 'info' },
  AT_ORIGIN_WAREHOUSE: { icon: 'warehouse', tone: 'info' },
  IN_TRANSIT: { icon: 'truck', tone: 'info' },
  AT_DESTINATION_WAREHOUSE: { icon: 'warehouse', tone: 'info' },
  OUT_FOR_DELIVERY: { icon: 'pin', tone: 'info' },
  DELIVERY_FAILED: { icon: 'alert', tone: 'danger' },
  READY_TO_COLLECT: { icon: 'box', tone: 'warning' },
  DELIVERED: { icon: 'check', tone: 'success' },
  RETURNING: { icon: 'back', tone: 'neutral' },
  RETURNED: { icon: 'back', tone: 'neutral' },
  CANCELED: { icon: 'cancel', tone: 'neutral' },
};
