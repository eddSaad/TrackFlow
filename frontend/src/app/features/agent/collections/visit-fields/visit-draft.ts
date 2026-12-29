import { required, schema, Schema, validate } from '@angular/forms/signals';
import { HalfDay, VisitTime } from '../../../../core/collections/collection.models';
import { halfDaysOf, visitDays } from '../../../../core/collections/visit-days';

/** What the agent chooses. Empty before the choice. */
export interface VisitDraft {
  day: string;
  halfDay: HalfDay | '';
}

export const EMPTY_VISIT: VisitDraft = { day: '', halfDay: '' };

/** The page can stay open for hours: `now` tells which choices are over. */
export function visitSchema(now: () => Date): Schema<VisitDraft> {
  return schema((visit) => {
    required(visit.day);
    validate(visit.day, ({ value }) =>
      value() && !visitDays(now()).includes(value()) ? { kind: 'visitOver' } : null,
    );
    required(visit.halfDay);
    validate(visit.halfDay, ({ value, valueOf }) => {
      const halfDay = value();
      const day = valueOf(visit.day);
      return halfDay && day && !halfDaysOf(day, now()).includes(halfDay)
        ? { kind: 'visitOver' }
        : null;
    });
  });
}

/** Only for a valid draft. */
export function toVisitTime({ day, halfDay }: VisitDraft): VisitTime {
  return { visitDay: day, halfDay: halfDay as HalfDay };
}
