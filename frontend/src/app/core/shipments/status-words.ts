import { ShipmentStatus } from './shipment.models';

const PUBLIC_WORDS: readonly ShipmentStatus[] = ['READY_TO_COLLECT', 'RETURNING', 'RETURNED'];
const SENDER_WORDS: readonly ShipmentStatus[] = ['IN_TRANSIT', 'RETURNING', 'RETURNED'];

// Translation keys. The other statuses have the same words for everybody.

/** For the public page: the reader can be the recipient. */
export function publicStatusKey(status: ShipmentStatus): string {
  return PUBLIC_WORDS.includes(status) ? `publicStatuses.${status}` : `statuses.${status}`;
}

export function senderStatusKey(status: ShipmentStatus, givenBack = false): string {
  if (givenBack) {
    return 'senderStatuses.TAKEN_BACK';
  }
  return SENDER_WORDS.includes(status) ? `senderStatuses.${status}` : `statuses.${status}`;
}
