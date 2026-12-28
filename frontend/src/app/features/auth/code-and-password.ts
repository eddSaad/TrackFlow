import { required, SchemaPath, validate } from '@angular/forms/signals';
import { matches } from '../../shared/forms/text-rules';

const MIN_CHARACTERS = 8;
/** Limit of BCrypt in the backend. An accented letter takes 2 bytes, an emoji 4. */
const MAX_BYTES = 72;

export function codeRules(path: SchemaPath<string>): void {
  required(path);
  matches(path, /^\d{6}$/, 'code');
}

export function newPasswordRules(path: SchemaPath<string>): void {
  required(path);
  validate(path, ({ value }) => {
    if (value() && value().length < MIN_CHARACTERS) {
      return { kind: 'passwordTooShort' };
    }
    return new TextEncoder().encode(value()).length > MAX_BYTES
      ? { kind: 'passwordTooLong' }
      : null;
  });
}
