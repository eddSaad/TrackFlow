interface FakeTokenOptions {
  roles?: string[];
  name?: string;
  agencyId?: string;
  cityCode?: string;
  driverType?: string;
  expiresInSeconds?: number;
}

export const FAKE_EMAIL = 'user@example.com';

export function fakeToken({
  roles = ['AGENT'],
  name,
  agencyId,
  cityCode,
  driverType,
  expiresInSeconds = 3600,
}: FakeTokenOptions = {}) {
  const exp = Math.floor(Date.now() / 1000) + expiresInSeconds;
  // As in a real token: UTF-8 bytes, in base64url.
  const bytes = new TextEncoder().encode(
    JSON.stringify({ sub: FAKE_EMAIL, name, agencyId, cityCode, driverType, roles, exp }),
  );
  const payload = btoa(String.fromCharCode(...bytes))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '');
  return `header.${payload}.signature`;
}
