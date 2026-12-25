import { IdType } from '../shipments/shipment.models';

export const EMPLOYEE_ROLES = ['AGENT', 'DISPATCHER', 'DELIVERY_PERSON'] as const;
export type EmployeeRole = (typeof EMPLOYEE_ROLES)[number];

export const DRIVER_TYPES = ['MOTORBIKE', 'VAN', 'INTERCITY'] as const;
export type DriverType = (typeof DRIVER_TYPES)[number];

export interface Driver {
  id: string;
  firstName: string;
  lastName: string;
  driverType: DriverType;
}

export interface StaffMember {
  id: string;
  firstName: string;
  lastName: string;
  idType: IdType;
  idNumber: string;
  email: string;
  phone: string;
  role: EmployeeRole | 'ADMIN';
  agencyId: string | null;
  cityCode: string | null;
  driverType: DriverType | null;
  active: boolean;
  activated: boolean;
}

/** Only the fields that the role uses: the backend refuses the others. */
export type Assignment =
  { agencyId: string } | { cityCode: string } | { cityCode: string; driverType: DriverType };

export type StaffUpdate = Pick<StaffMember, 'firstName' | 'lastName' | 'phone'> & Assignment;

export type NewStaffMember = StaffUpdate &
  Pick<StaffMember, 'idType' | 'idNumber' | 'email'> & { role: EmployeeRole };

/** An empty text, or null, filters nothing. */
export interface StaffFilter {
  role: EmployeeRole | null;
  agencyId: string;
  cityCode: string;
  active: boolean | null;
}

export interface StaffPage {
  content: StaffMember[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type StaffState = 'ACTIVE' | 'INVITED' | 'DEACTIVATED';

export function staffState({ active, activated }: StaffMember): StaffState {
  if (!active) {
    return 'DEACTIVATED';
  }
  return activated ? 'ACTIVE' : 'INVITED';
}
