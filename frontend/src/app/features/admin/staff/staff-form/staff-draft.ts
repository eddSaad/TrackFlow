import { applyWhen, email, required, SchemaFn } from '@angular/forms/signals';
import { Agency } from '../../../../core/network/network.models';
import { IdType } from '../../../../core/shipments/shipment.models';
import {
  Assignment,
  DriverType,
  EmployeeRole,
  NewStaffMember,
  StaffMember,
  StaffUpdate,
} from '../../../../core/staff/staff.models';
import { matches, requiredText } from '../../../../shared/forms/text-rules';

export interface StaffDraft {
  role: EmployeeRole;
  firstName: string;
  lastName: string;
  idType: IdType;
  idNumber: string;
  email: string;
  phone: string;
  cityCode: string;
  agencyId: string;
  driverType: DriverType | '';
}

const EMPTY_DRAFT: StaffDraft = {
  role: 'AGENT',
  firstName: '',
  lastName: '',
  idType: 'CIN',
  idNumber: '',
  email: '',
  phone: '',
  cityCode: '',
  agencyId: '',
  driverType: '',
};

/** A deactivated agency is left empty, but not its city: the backend would refuse the agency. */
export function toStaffDraft(member: StaffMember | null, agencies: readonly Agency[]): StaffDraft {
  if (!member || member.role === 'ADMIN') {
    return EMPTY_DRAFT;
  }
  const agency = agencies.find(({ id }) => id === member.agencyId);
  return {
    role: member.role,
    firstName: member.firstName,
    lastName: member.lastName,
    idType: member.idType,
    idNumber: member.idNumber,
    email: member.email,
    phone: member.phone,
    cityCode: agency?.cityCode ?? member.cityCode ?? '',
    agencyId: agency?.active ? agency.id : '',
    driverType: member.driverType ?? '',
  };
}

/** The ID and the email never change after the creation. */
export function staffDraftSchema(adding: () => boolean): SchemaFn<StaffDraft> {
  return (path) => {
    requiredText(path.firstName, 100);
    requiredText(path.lastName, 100);
    applyWhen(path, adding, (added) => {
      requiredText(added.idNumber, 30);
      requiredText(added.email, 255);
      email(added.email);
    });
    requiredText(path.phone, 16);
    matches(path.phone, /^\+?[0-9]{8,15}$/, 'phone');
    required(path.cityCode);
    required(path.agencyId, { when: ({ valueOf }) => valueOf(path.role) === 'AGENT' });
    required(path.driverType, { when: ({ valueOf }) => valueOf(path.role) === 'DELIVERY_PERSON' });
  };
}

export function toStaffUpdate(draft: StaffDraft): StaffUpdate {
  return {
    firstName: draft.firstName.trim(),
    lastName: draft.lastName.trim(),
    phone: draft.phone.trim(),
    ...toAssignment(draft),
  };
}

export function toNewStaffMember(draft: StaffDraft): NewStaffMember {
  return {
    ...toStaffUpdate(draft),
    role: draft.role,
    idType: draft.idType,
    idNumber: draft.idNumber.trim(),
    email: draft.email.trim(),
  };
}

function toAssignment({ role, agencyId, cityCode, driverType }: StaffDraft): Assignment {
  if (role === 'AGENT') {
    return { agencyId };
  }
  return role === 'DELIVERY_PERSON' && driverType ? { cityCode, driverType } : { cityCode };
}
