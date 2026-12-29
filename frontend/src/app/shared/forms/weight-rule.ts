import { required, SchemaPath, validate } from '@angular/forms/signals';

/** Weight of a parcel, as it is typed: a text, up to `max` kg, with 2 decimals. */
export function parcelWeight(
  path: SchemaPath<string>,
  max: () => number,
  tooHeavyKind: () => string = () => 'tooHeavy',
): void {
  required(path);
  validate(path, ({ value }) => {
    const weight = value();
    if (!weight) {
      return null;
    }
    if (!(Number(weight) > 0)) {
      return { kind: 'notPositive' };
    }
    if (Number(weight) > max()) {
      return { kind: tooHeavyKind() };
    }
    return /^\d*(\.\d{1,2})?$/.test(weight) ? null : { kind: 'tooManyDecimals' };
  });
}
