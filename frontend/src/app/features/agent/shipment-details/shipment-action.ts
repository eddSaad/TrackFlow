import { Observable } from 'rxjs';
import { Settlement, settlementKind } from '../../../core/shipments/settlement';
import { ShipmentApi } from '../../../core/shipments/shipment-api';
import { AgentAction, Shipment } from '../../../core/shipments/shipment.models';

/** The actions with a button and a dialog. A call has its own form. */
export type ConfirmedAction = Exclude<AgentAction, 'ADD_CALL'>;

interface ActionSettings {
  /** Group of translations, under "agent". */
  texts: string;
  send: (api: ShipmentApi, shipment: Shipment) => Observable<Shipment>;
  /** Who takes the parcel, when the agent must check an ID card. */
  person?: (shipment: Shipment) => string;
  /** What the sender gets or pays. Each kind has its own texts. */
  cash?: (shipment: Shipment) => Settlement | null;
  danger?: boolean;
}

export const SHIPMENT_ACTIONS: Record<ConfirmedAction, ActionSettings> = {
  HAND_OVER: {
    texts: 'handOver',
    send: (api, { trackingNumber }) => api.handOver(trackingNumber),
    person: (shipment) => shipment.recipient.name,
  },
  GIVE_BACK: {
    texts: 'giveBack',
    send: (api, { trackingNumber, settlement }) =>
      api.giveBack(trackingNumber, settlement?.amount ?? null),
    person: (shipment) => shipment.senderName,
    cash: ({ settlement }) => settlement,
  },
  SEND_BACK: {
    texts: 'sendBack',
    send: (api, { trackingNumber }) => api.sendBack(trackingNumber),
  },
  CANCEL: {
    texts: 'cancel',
    send: (api, { trackingNumber, cancelRefund }) => api.cancel(trackingNumber, cancelRefund),
    cash: ({ cancelRefund }) =>
      cancelRefund === null ? null : { type: 'REFUND', amount: cancelRefund },
    danger: true,
  },
};

/** Translation key of a text that depends on the cash, such as "agent.cancel.done.REFUND". */
export function cashTextKey(action: ConfirmedAction, name: string, shipment: Shipment): string {
  const { texts, cash } = SHIPMENT_ACTIONS[action];
  const settlement = cash?.(shipment);
  const key = `agent.${texts}.${name}`;
  return settlement ? `${key}.${settlementKind(settlement)}` : key;
}

/** In the order of their buttons. */
export function confirmedActions({ allowedActions }: Shipment): ConfirmedAction[] {
  const actions = Object.keys(SHIPMENT_ACTIONS) as ConfirmedAction[];
  return actions.filter((action) => allowedActions.includes(action));
}
