import { required, schema, validate } from '@angular/forms/signals';
import { matches } from '../../../shared/forms/text-rules';

const MIN_CHARACTERS = 8;
/** Limit of BCrypt in the backend. An accented letter takes 2 bytes, an emoji 4. */
const MAX_BYTES = 72;

export const newPasswordSchema = schema<{ code: string; newPassword: string }>((path) => {
  required(path.code);
  matches(path.code, /^\d{6}$/, 'code');
  required(path.newPassword);
  validate(path.newPassword, ({ value }) => {
    if (value() && value().length < MIN_CHARACTERS) {
      return { kind: 'passwordTooShort' };
    }
    return new TextEncoder().encode(value()).length > MAX_BYTES
      ? { kind: 'passwordTooLong' }
      : null;
  });
});
