import {
  applyWhen,
  email,
  required,
  requiredError,
  SchemaFn,
  SchemaPath,
  validate,
} from '@angular/forms/signals';
import {
  DeliveryMode,
  IdType,
  NewShipment,
  QuoteRequest,
} from '../../../../core/shipments/shipment.models';
import { limitLength, matches, requiredText } from '../../../../shared/forms/text-rules';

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

export interface DestinationDraft {
  regionCode: string;
  cityCode: string;
  agencyId: string;
  deliveryMode: DeliveryMode;
  streetAddress: string;
}

/** What the agent types. The weight stays a text until it is sent, as in the input. */
export interface ShipmentDraft {
  sender: SenderDraft;
  recipient: { name: string; phone: string; email: string };
  destination: DestinationDraft;
  weight: string;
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

export const EMPTY_DRAFT: ShipmentDraft = {
  sender: EMPTY_SENDER,
  recipient: { name: '', phone: '', email: '' },
  destination: {
    regionCode: '',
    cityCode: '',
    agencyId: '',
    deliveryMode: 'AGENCY',
    streetAddress: '',
  },
  weight: '',
};

const MAX_WEIGHT_KG = 100;

export function shipmentDraftSchema(ownAgencyId: () => string | null): SchemaFn<ShipmentDraft> {
  return ({ sender, recipient, destination, weight }) => {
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

    requiredText(recipient.name, 200);
    phoneNumber(recipient.phone);
    optionalEmail(recipient.email);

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
      (home) => requiredText(home.streetAddress, 255),
    );

    required(weight);
    validate(weight, ({ value }) => (value() ? weightError(value()) : null));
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

function weightError(weight: string): { kind: string } | null {
  if (!(Number(weight) > 0)) {
    return { kind: 'notPositive' };
  }
  if (Number(weight) > MAX_WEIGHT_KG) {
    return { kind: 'tooHeavy' };
  }
  return /^\d*(\.\d{1,2})?$/.test(weight) ? null : { kind: 'tooManyDecimals' };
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
  const { sender, recipient, destination } = draft;
  return {
    ...toQuoteRequest(draft),
    requestId,
    sender: {
      idType: sender.idType,
      idNumber: sender.idNumber.trim(),
      firstName: sender.firstName.trim(),
      lastName: sender.lastName.trim(),
      phone: sender.phone.trim(),
      email: sender.email.trim() || null,
    },
    recipient: {
      name: recipient.name.trim(),
      phone: recipient.phone.trim(),
      email: recipient.email.trim() || null,
    },
    streetAddress: destination.deliveryMode === 'HOME' ? destination.streetAddress.trim() : null,
    cashReceived,
  };
}
