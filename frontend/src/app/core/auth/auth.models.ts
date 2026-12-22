export const ROLES = ['ADMIN', 'AGENT', 'CUSTOMER', 'DELIVERY_PERSON'] as const;
export type Role = (typeof ROLES)[number];

export const ROLE_HOME: Record<Role, string> = {
  ADMIN: '/admin',
  AGENT: '/agent',
  CUSTOMER: '/customer',
  DELIVERY_PERSON: '/driver',
};

export interface Credentials {
  email: string;
  password: string;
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
  role: Role;
  expiresAt: number;
}
