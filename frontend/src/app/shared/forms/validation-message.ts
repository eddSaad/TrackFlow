import { MaxLengthValidationError, ValidationError } from '@angular/forms/signals';

export interface ValidationMessage {
  key: string;
  params: Record<string, number>;
}

const TRANSLATED_KINDS = [
  'required',
  'email',
  'notPositive',
  'tooHeavy',
  'tooHeavyForDriver',
  'tooHeavyForMotorbike',
  'visitOver',
  'tooManyDecimals',
  'ownAgency',
  'phone',
  'internationalPhone',
  'latinName',
  'code',
  'passwordTooShort',
  'passwordTooLong',
];

export function toValidationMessage(error: ValidationError): ValidationMessage {
  if (error instanceof MaxLengthValidationError) {
    return { key: 'validation.maxLength', params: { max: error.maxLength } };
  }
  const kind = TRANSLATED_KINDS.includes(error.kind) ? error.kind : 'invalid';
  return { key: `validation.${kind}`, params: {} };
}
