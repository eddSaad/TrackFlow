import { apply, required, SchemaFn } from '@angular/forms/signals';
import { NewCollection } from '../../../../core/collections/collection.models';
import { QuoteRequest } from '../../../../core/shipments/shipment.models';
import { requiredText } from '../../../../shared/forms/text-rules';
import {
  EMPTY_VISIT,
  toVisitTime,
  VisitDraft,
  visitSchema,
} from '../../collections/visit-fields/visit-draft';
import {
  ADDRESS_MAX_LENGTH,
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

export const WEIGHT_CLASSES = ['upTo20', 'moreThan20'] as const;
type WeightClass = (typeof WEIGHT_CLASSES)[number];

/** Nobody has weighed the parcel yet: the price is only the lowest one. */
const LOWEST_WEIGHT_KG = 5;

/** What the agent types during the call of the sender. */
export interface CollectionDraft {
  sender: SenderDraft;
  collectionAddress: string;
  visit: VisitDraft;
  weight: WeightClass | '';
  recipient: RecipientDraft;
  destination: DestinationDraft;
}

export const EMPTY_COLLECTION: CollectionDraft = {
  sender: EMPTY_SENDER,
  collectionAddress: '',
  visit: EMPTY_VISIT,
  weight: '',
  recipient: EMPTY_RECIPIENT,
  destination: EMPTY_DESTINATION,
};

export function collectionDraftSchema(
  ownAgencyId: () => string | null,
  now: () => Date,
): SchemaFn<CollectionDraft> {
  return ({ sender, collectionAddress, visit, weight, recipient, destination }) => {
    apply(sender, senderSchema);
    requiredText(collectionAddress, ADDRESS_MAX_LENGTH);
    apply(visit, visitSchema(now));
    required(weight);
    apply(recipient, recipientSchema);
    apply(destination, destinationSchema(ownAgencyId));
  };
}

export function toLowestQuote({ agencyId, deliveryMode }: DestinationDraft): QuoteRequest {
  return {
    destinationAgencyId: agencyId,
    deliveryMode,
    weightKg: LOWEST_WEIGHT_KG,
    collectedAtHome: true,
  };
}

export function toNewCollection(draft: CollectionDraft, requestId: string): NewCollection {
  return {
    ...toDestination(draft.destination),
    ...toVisitTime(draft.visit),
    requestId,
    sender: toSender(draft.sender),
    collectionAddress: draft.collectionAddress.trim(),
    recipient: toRecipient(draft.recipient),
    moreThan20Kg: draft.weight === 'moreThan20',
  };
}
