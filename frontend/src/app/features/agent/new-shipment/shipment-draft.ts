import {
  email,
  maxLengthError,
  required,
  requiredError,
  schema,
  SchemaPath,
  validate,
} from '@angular/forms/signals';
import { IdType, NewShipment } from '../../../core/shipments/shipment.models';

/** What the agent types. The weight stays a text until it is sent, as in the input. */
export interface ShipmentDraft {
  idType: IdType;
  idNumber: string;
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  originAddress: string;
  destinationAddress: string;
  pickupDate: string;
  weight: string;
}

export const EMPTY_DRAFT: ShipmentDraft = {
  idType: 'CIN',
  idNumber: '',
  firstName: '',
  lastName: '',
  phone: '',
  email: '',
  originAddress: '',
  destinationAddress: '',
  pickupDate: '',
  weight: '',
};

const ISO_DAY = /^\d{4}-\d{2}-\d{2}$/;

export const shipmentDraftSchema = schema<ShipmentDraft>((path) => {
  requiredText(path.idNumber, 30);
  requiredText(path.firstName, 100);
  requiredText(path.lastName, 100);
  requiredText(path.phone, 20);
  requiredText(path.originAddress, 255);
  requiredText(path.destinationAddress, 255);
  limitLength(path.email, 255);
  email(path.email);
  required(path.pickupDate);
  validate(path.pickupDate, ({ value }) => {
    if (!value()) {
      return null;
    }
    if (!ISO_DAY.test(value())) {
      return { kind: 'invalid' };
    }
    return value() < today() ? { kind: 'pastDate' } : null;
  });
  required(path.weight);
  validate(path.weight, ({ value }) =>
    value() && !(Number(value()) > 0) ? { kind: 'notPositive' } : null,
  );
});

export function toNewShipment(draft: ShipmentDraft): NewShipment {
  return {
    originAddress: draft.originAddress.trim(),
    destinationAddress: draft.destinationAddress.trim(),
    pickupDate: draft.pickupDate,
    weightKg: Number(draft.weight),
    customerDTO: {
      idType: draft.idType,
      idNumber: draft.idNumber.trim(),
      firstName: draft.firstName.trim(),
      lastName: draft.lastName.trim(),
      phone: draft.phone.trim(),
      email: draft.email.trim() || null,
    },
  };
}

function requiredText(path: SchemaPath<string>, max: number): void {
  required(path);
  // The backend also refuses a text made only of spaces.
  validate(path, ({ value }) => (value() && !value().trim() ? requiredError() : null));
  limitLength(path, max);
}

// Not the built-in maxLength(): it would silently cut a pasted text instead of showing an error.
function limitLength(path: SchemaPath<string>, max: number): void {
  validate(path, ({ value }) => (value().trim().length > max ? maxLengthError(max) : null));
}

function today(): string {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}
