import { Observable } from 'rxjs';
import { ShipmentApi } from '../../../core/shipments/shipment-api';
import { AgentAction, Shipment } from '../../../core/shipments/shipment.models';

/** The actions with a button and a dialog. A call has its own form. */
export type ConfirmedAction = Exclude<AgentAction, 'ADD_CALL'>;

interface ActionSettings {
  /** Group of translations, under "agent". */
  texts: string;
  send: (api: ShipmentApi, trackingNumber: string) => Observable<Shipment>;
  /** Who takes the parcel, when the agent must check an ID card. */
  person?: (shipment: Shipment) => string;
  danger?: boolean;
}

export const SHIPMENT_ACTIONS: Record<ConfirmedAction, ActionSettings> = {
  HAND_OVER: {
    texts: 'handOver',
    send: (api, trackingNumber) => api.handOver(trackingNumber),
    person: (shipment) => shipment.recipient.name,
  },
  GIVE_BACK: {
    texts: 'giveBack',
    send: (api, trackingNumber) => api.giveBack(trackingNumber),
    person: (shipment) => shipment.senderName,
  },
  SEND_BACK: {
    texts: 'sendBack',
    send: (api, trackingNumber) => api.sendBack(trackingNumber),
  },
  CANCEL: {
    texts: 'cancel',
    send: (api, trackingNumber) => api.cancel(trackingNumber),
    danger: true,
  },
};

/** In the order of their buttons. */
export function confirmedActions({ allowedActions }: Shipment): ConfirmedAction[] {
  const actions = Object.keys(SHIPMENT_ACTIONS) as ConfirmedAction[];
  return actions.filter((action) => allowedActions.includes(action));
}
