import { StaffMember, StaffPage } from './staff.models';

export function fakeMember(changes: Partial<StaffMember> = {}): StaffMember {
  return {
    id: 'staff-1',
    firstName: 'Sara',
    lastName: 'Alami',
    idType: 'CIN',
    idNumber: 'AB123456',
    email: 'sara@example.com',
    phone: '+212600000001',
    role: 'AGENT',
    agencyId: 'agency-1',
    cityCode: 'MAR',
    driverType: null,
    active: true,
    activated: true,
    ...changes,
  };
}

export function fakePage(content: StaffMember[], changes: Partial<StaffPage> = {}): StaffPage {
  const totalElements = content.length;
  return { content, page: 0, size: 20, totalElements, totalPages: 1, ...changes };
}
