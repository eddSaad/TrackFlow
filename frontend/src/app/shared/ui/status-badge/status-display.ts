import { ShipmentStatus } from '../../../core/shipments/shipment.models';
import { BadgeTone } from '../badge/badge';
import { IconName } from '../icon/icons';

export const STATUS_DISPLAY: Record<ShipmentStatus, { icon: IconName; tone: BadgeTone }> = {
  CREATED: { icon: 'box', tone: 'neutral' },
  PICKED_UP: { icon: 'pickup', tone: 'info' },
  IN_TRANSIT: { icon: 'truck', tone: 'info' },
  OUT_FOR_DELIVERY: { icon: 'pin', tone: 'info' },
  DELIVERED: { icon: 'check', tone: 'success' },
  FAILED: { icon: 'alert', tone: 'danger' },
  CANCELED: { icon: 'cancel', tone: 'neutral' },
  RETURNED: { icon: 'back', tone: 'neutral' },
};
