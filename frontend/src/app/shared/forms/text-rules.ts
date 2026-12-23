import {
  maxLengthError,
  required,
  requiredError,
  SchemaPath,
  validate,
} from '@angular/forms/signals';

export function requiredText(path: SchemaPath<string>, max: number): void {
  required(path);
  // The backend also refuses a text made only of spaces.
  validate(path, ({ value }) => (value() && !value().trim() ? requiredError() : null));
  limitLength(path, max);
}

// Not the built-in maxLength(): it would silently cut a pasted text instead of showing an error.
export function limitLength(path: SchemaPath<string>, max: number): void {
  validate(path, ({ value }) => (value().trim().length > max ? maxLengthError(max) : null));
}

/** An empty text is accepted: combine it with requiredText(). */
export function matches(path: SchemaPath<string>, format: RegExp, kind: string): void {
  validate(path, ({ value }) => (value() && !format.test(value().trim()) ? { kind } : null));
}
