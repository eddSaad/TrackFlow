import {
  applyWhen,
  email,
  FieldTree,
  required,
  requiredError,
  schema,
  SchemaFn,
  SchemaPath,
  validate,
} from '@angular/forms/signals';
import { DeliveryMode, IdType, Recipient, Sender } from '../../../core/shipments/shipment.models';
import { limitLength, matches, requiredText } from '../../../shared/forms/text-rules';

export interface SenderDraft {
  idType: IdType;
  idNumber: string;
  /** Result of the search of this ID. Empty before the answer. */
  customer: 'known' | 'new' | '';
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
}

export interface RecipientDraft {
  name: string;
  phone: string;
  email: string;
}

export interface DestinationDraft {
  regionCode: string;
  cityCode: string;
  agencyId: string;
  deliveryMode: DeliveryMode;
  streetAddress: string;
}

export const EMPTY_SENDER: SenderDraft = {
  idType: 'CIN',
  idNumber: '',
  customer: '',
  firstName: '',
  lastName: '',
  phone: '',
  email: '',
};

export const EMPTY_RECIPIENT: RecipientDraft = { name: '', phone: '', email: '' };

export const EMPTY_DESTINATION: DestinationDraft = {
  regionCode: '',
  cityCode: '',
  agencyId: '',
  deliveryMode: 'AGENCY',
  streetAddress: '',
};

export const ADDRESS_MAX_LENGTH = 255;

export const senderSchema = schema<SenderDraft>((sender) => {
  requiredText(sender.idNumber, 30);
  validate(sender.customer, ({ value, valueOf }) =>
    !value() && valueOf(sender.idNumber).trim() ? requiredError() : null,
  );
  applyWhen(
    sender,
    ({ value }) => value().customer === 'new',
    (customer) => {
      requiredText(customer.firstName, 100);
      requiredText(customer.lastName, 100);
    },
  );
  applyWhen(
    sender,
    ({ value }) => value().customer !== '',
    (customer) => {
      phoneNumber(customer.phone);
      optionalEmail(customer.email);
    },
  );
});

export const recipientSchema = schema<RecipientDraft>((recipient) => {
  requiredText(recipient.name, 200);
  phoneNumber(recipient.phone);
  optionalEmail(recipient.email);
});

export function destinationSchema(ownAgencyId: () => string | null): SchemaFn<DestinationDraft> {
  return (destination) => {
    required(destination.regionCode);
    required(destination.cityCode);
    required(destination.agencyId);
    validate(destination.agencyId, ({ value, valueOf }) =>
      value() === ownAgencyId() && valueOf(destination.deliveryMode) === 'AGENCY'
        ? { kind: 'ownAgency' }
        : null,
    );
    applyWhen(
      destination,
      ({ value }) => value().deliveryMode === 'HOME',
      (home) => requiredText(home.streetAddress, ADDRESS_MAX_LENGTH),
    );
  };
}

function phoneNumber(path: SchemaPath<string>): void {
  requiredText(path, 16);
  matches(path, /^\+?[0-9]{8,15}$/, 'phone');
}

function optionalEmail(path: SchemaPath<string>): void {
  limitLength(path, 255);
  email(path);
}

export function toSender(draft: SenderDraft): Sender {
  return {
    idType: draft.idType,
    idNumber: draft.idNumber.trim(),
    firstName: draft.firstName.trim(),
    lastName: draft.lastName.trim(),
    phone: draft.phone.trim(),
    email: draft.email.trim() || null,
  };
}

export function toRecipient(draft: RecipientDraft): Recipient {
  return {
    name: draft.name.trim(),
    phone: draft.phone.trim(),
    email: draft.email.trim() || null,
  };
}

export function toDestination({ agencyId, deliveryMode, streetAddress }: DestinationDraft) {
  return {
    destinationAgencyId: agencyId,
    deliveryMode,
    streetAddress: deliveryMode === 'HOME' ? streetAddress.trim() : null,
  };
}

/** For a form that starts with its sender. */
export function focusFirstError<T>(form: FieldTree<T>, sender: FieldTree<SenderDraft>): void {
  // The result of the search has no field of its own.
  const field = sender.customer().invalid() ? sender.idNumber : form().errorSummary()[0]?.fieldTree;
  field?.().focusBoundControl();
}
