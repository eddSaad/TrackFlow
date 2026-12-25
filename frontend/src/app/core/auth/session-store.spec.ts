import { TestBed } from '@angular/core/testing';
import { FAKE_EMAIL, fakeToken } from './fake-token.testing';
import { SessionStore } from './session-store';

const STORAGE_KEY = 'trackflow.token';

describe('SessionStore', () => {
  beforeEach(() => sessionStorage.clear());

  function expectNoSession(store: SessionStore): void {
    expect(store.user()).toBeNull();
    expect(store.role()).toBeNull();
    expect(store.agencyId()).toBeNull();
    expect(store.token()).toBeNull();
    expect(store.isActive()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
  }

  it('starts a session from a valid token', () => {
    const store = TestBed.inject(SessionStore);
    const token = fakeToken({ roles: ['CUSTOMER'] });

    expect(store.start(token)).toBe(true);

    expect(store.user()).toBe(FAKE_EMAIL);
    expect(store.role()).toBe('CUSTOMER');
    expect(store.isActive()).toBe(true);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBe(token);
  });

  it.each(['Élodie Benaïssa', 'سارة العلمي'])('reads the name "%s"', (name) => {
    const store = TestBed.inject(SessionStore);

    store.start(fakeToken({ name }));

    expect(store.name()).toBe(name);
  });

  it.each([undefined, '  '])('has no name when the claim is "%s"', (name) => {
    const store = TestBed.inject(SessionStore);

    expect(store.start(fakeToken({ name }))).toBe(true);

    expect(store.name()).toBeNull();
    expect(store.user()).toBe(FAKE_EMAIL);
  });

  it.each([
    ['VAN', 'VAN'],
    [undefined, null],
    ['ROCKET', null],
  ])('reads the driver type "%s" as %s', (driverType, expected) => {
    const store = TestBed.inject(SessionStore);

    expect(store.start(fakeToken({ roles: ['DELIVERY_PERSON'], driverType }))).toBe(true);

    expect(store.driverType()).toBe(expected);
  });

  it('reads the agency of an agent', () => {
    const store = TestBed.inject(SessionStore);

    store.start(fakeToken({ agencyId: 'agency-1' }));

    expect(store.agencyId()).toBe('agency-1');
  });

  it('has no agency when the claim is missing', () => {
    const store = TestBed.inject(SessionStore);

    expect(store.start(fakeToken())).toBe(true);

    expect(store.agencyId()).toBeNull();
  });

  it('accepts the role DISPATCHER', () => {
    const store = TestBed.inject(SessionStore);

    expect(store.start(fakeToken({ roles: ['DISPATCHER'] }))).toBe(true);

    expect(store.role()).toBe('DISPATCHER');
  });

  it('reads the city of an employee, null when it is absent', () => {
    const store = TestBed.inject(SessionStore);

    store.start(fakeToken({ roles: ['DISPATCHER'], cityCode: 'MAR' }));
    expect(store.cityCode()).toBe('MAR');

    store.start(fakeToken());
    expect(store.cityCode()).toBeNull();
  });

  it('restores a saved token that is still valid', () => {
    sessionStorage.setItem(STORAGE_KEY, fakeToken());

    const store = TestBed.inject(SessionStore);

    expect(store.role()).toBe('AGENT');
    expect(store.isActive()).toBe(true);
  });

  it('does not restore an expired token', () => {
    sessionStorage.setItem(STORAGE_KEY, fakeToken({ expiresInSeconds: -1 }));

    expectNoSession(TestBed.inject(SessionStore));
  });

  it('is no longer active once the token expires', () => {
    vi.useFakeTimers();
    try {
      const store = TestBed.inject(SessionStore);
      store.start(fakeToken({ expiresInSeconds: 60 }));

      vi.advanceTimersByTime(61_000);

      expect(store.isActive()).toBe(false);
    } finally {
      vi.useRealTimers();
    }
  });

  it.each([
    ['text without parts', 'not-a-token'],
    ['a payload that is not JSON', `a.${btoa('oops')}.c`],
    ['a payload without the expected claims', `a.${btoa('{}')}.c`],
    ['a role unknown to the front end', fakeToken({ roles: ['SERVICE'] })],
  ])('rejects %s', (_case, token) => {
    const store = TestBed.inject(SessionStore);

    expect(store.start(token)).toBe(false);

    expectNoSession(store);
  });

  it('forgets everything on logout', () => {
    const store = TestBed.inject(SessionStore);
    store.start(fakeToken());

    store.clear();

    expectNoSession(store);
  });
});
