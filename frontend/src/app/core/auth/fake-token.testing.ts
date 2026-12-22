interface FakeTokenOptions {
  roles?: string[];
  expiresInSeconds?: number;
}

export const FAKE_EMAIL = 'user@example.com';

export function fakeToken({ roles = ['AGENT'], expiresInSeconds = 3600 }: FakeTokenOptions = {}) {
  const exp = Math.floor(Date.now() / 1000) + expiresInSeconds;
  const payload = btoa(JSON.stringify({ sub: FAKE_EMAIL, roles, exp }));
  return `header.${payload}.signature`;
}
