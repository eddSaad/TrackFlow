import { DRIVER_TYPES } from '../staff/staff.models';
import { ROLES, Session } from './auth.models';

interface TokenPayload {
  sub: string;
  name?: unknown;
  agencyId?: unknown;
  cityCode?: unknown;
  driverType?: unknown;
  roles: unknown[];
  exp: number;
}

/** Returns null when the token cannot be used: malformed, or without a role known to the front end. */
export function parseToken(token: string): Session | null {
  const payload = decodePayload(token);
  if (!isTokenPayload(payload)) {
    return null;
  }
  const role = ROLES.find((known) => payload.roles.includes(known));
  if (!role) {
    return null;
  }
  return {
    token,
    role,
    name: textOrNull(payload.name),
    agencyId: textOrNull(payload.agencyId),
    cityCode: textOrNull(payload.cityCode),
    driverType: DRIVER_TYPES.find((known) => known === payload.driverType) ?? null,
    email: payload.sub,
    expiresAt: payload.exp * 1000,
  };
}

function textOrNull(claim: unknown): string | null {
  return typeof claim === 'string' ? claim.trim() || null : null;
}

function decodePayload(token: string): unknown {
  try {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const bytes = Uint8Array.from(atob(base64), (char) => char.charCodeAt(0));
    return JSON.parse(new TextDecoder().decode(bytes));
  } catch {
    return null;
  }
}

function isTokenPayload(value: unknown): value is TokenPayload {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const { sub, roles, exp } = value as Partial<TokenPayload>;
  return typeof sub === 'string' && Array.isArray(roles) && typeof exp === 'number';
}
