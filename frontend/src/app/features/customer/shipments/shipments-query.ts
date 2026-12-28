import { SHIPMENT_GROUPS, ShipmentGroup } from '../../../core/shipments/customer-shipment.models';

/** The group in the URL can be typed by hand: a value that means nothing filters nothing. */
export function toGroup(value: string | undefined): ShipmentGroup {
  return SHIPMENT_GROUPS.find((group) => group === value) ?? 'ALL';
}
