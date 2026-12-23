import { ROLES, Session } from './auth.models';

interface TokenPayload {
  sub: string;
  name?: unknown;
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
  const name = typeof payload.name === 'string' ? payload.name.trim() || null : null;
  return { token, role, name, email: payload.sub, expiresAt: payload.exp * 1000 };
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
