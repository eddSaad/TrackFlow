import { ShipmentStatus } from '../../../core/shipments/shipment.models';
import { IconName } from '../icon/icons';

type StatusTone = 'neutral' | 'info' | 'success' | 'danger';

export const STATUS_DISPLAY: Record<ShipmentStatus, { icon: IconName; tone: StatusTone }> = {
  CREATED: { icon: 'box', tone: 'neutral' },
  PICKED_UP: { icon: 'pickup', tone: 'info' },
  IN_TRANSIT: { icon: 'truck', tone: 'info' },
  OUT_FOR_DELIVERY: { icon: 'pin', tone: 'info' },
  DELIVERED: { icon: 'check', tone: 'success' },
  FAILED: { icon: 'alert', tone: 'danger' },
  CANCELED: { icon: 'cancel', tone: 'neutral' },
  RETURNED: { icon: 'back', tone: 'neutral' },
};
