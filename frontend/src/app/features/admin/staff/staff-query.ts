import { EMPLOYEE_ROLES, EmployeeRole } from '../../../core/staff/staff.models';

// The query parameters can be typed by hand: a value that means nothing filters nothing.

export function toText(value: string | undefined): string {
  return value ?? '';
}

export function toRole(value: string | undefined): EmployeeRole | null {
  return EMPLOYEE_ROLES.find((role) => role === value) ?? null;
}

export function toActive(value: string | undefined): boolean | null {
  return value === 'true' || value === 'false' ? value === 'true' : null;
}

/** The first page is 1, as on the screen. */
export function toPageNumber(value: string | undefined): number {
  const page = Number(value);
  return Number.isInteger(page) && page > 0 ? page : 1;
}
