import { DriverType } from '../staff/staff.models';

export const ROLES = ['ADMIN', 'AGENT', 'CUSTOMER', 'DISPATCHER', 'DELIVERY_PERSON'] as const;
export type Role = (typeof ROLES)[number];

export const ROLE_HOME: Record<Role, string> = {
  ADMIN: '/admin',
  AGENT: '/agent',
  CUSTOMER: '/customer',
  DISPATCHER: '/dispatcher',
  DELIVERY_PERSON: '/driver',
};

export interface Credentials {
  email: string;
  password: string;
}

export interface PasswordReset {
  email: string;
  code: string;
  newPassword: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  expirationInstant: string;
}

export interface Session {
  token: string;
  email: string;
  /** Null for a token without the claim. */
  name: string | null;
  role: Role;
  /** Agency of an agent. Null for the other roles, and for an agent without an agency. */
  agencyId: string | null;
  /** City where an employee works. Null for the other users. */
  cityCode: string | null;
  /** Null for the other roles, and for a token older than the claim. */
  driverType: DriverType | null;
  expiresAt: number;
}
