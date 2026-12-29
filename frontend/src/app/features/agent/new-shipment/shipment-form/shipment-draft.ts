import { apply, SchemaFn } from '@angular/forms/signals';
import { NewShipment, QuoteRequest } from '../../../../core/shipments/shipment.models';
import { parcelWeight } from '../../../../shared/forms/weight-rule';
import {
  DestinationDraft,
  destinationSchema,
  EMPTY_DESTINATION,
  EMPTY_RECIPIENT,
  EMPTY_SENDER,
  RecipientDraft,
  recipientSchema,
  SenderDraft,
  senderSchema,
  toDestination,
  toRecipient,
  toSender,
} from '../../form-sections/section-drafts';

/** What the agent types. The weight stays a text until it is sent, as in the input. */
export interface ShipmentDraft {
  sender: SenderDraft;
  recipient: RecipientDraft;
  destination: DestinationDraft;
  weight: string;
}

export const EMPTY_DRAFT: ShipmentDraft = {
  sender: EMPTY_SENDER,
  recipient: EMPTY_RECIPIENT,
  destination: EMPTY_DESTINATION,
  weight: '',
};

const MAX_WEIGHT_KG = 100;

export function shipmentDraftSchema(ownAgencyId: () => string | null): SchemaFn<ShipmentDraft> {
  return ({ sender, recipient, destination, weight }) => {
    apply(sender, senderSchema);
    apply(recipient, recipientSchema);
    apply(destination, destinationSchema(ownAgencyId));
    parcelWeight(weight, () => MAX_WEIGHT_KG);
  };
}

export function toQuoteRequest({ destination, weight }: ShipmentDraft): QuoteRequest {
  return {
    destinationAgencyId: destination.agencyId,
    deliveryMode: destination.deliveryMode,
    weightKg: Number(weight),
  };
}

export function toNewShipment(
  draft: ShipmentDraft,
  requestId: string,
  cashReceived: number,
): NewShipment {
  return {
    ...toQuoteRequest(draft),
    ...toDestination(draft.destination),
    requestId,
    sender: toSender(draft.sender),
    recipient: toRecipient(draft.recipient),
    cashReceived,
  };
}
