import { computed, Injectable, signal } from '@angular/core';
import { Session } from './auth.models';
import { parseToken } from './token-parser';

const STORAGE_KEY = 'trackflow.token';

@Injectable({ providedIn: 'root' })
export class SessionStore {
  private readonly session = signal<Session | null>(null);

  readonly user = computed(() => this.session()?.email ?? null);
  readonly name = computed(() => this.session()?.name ?? null);
  readonly role = computed(() => this.session()?.role ?? null);
  readonly agencyId = computed(() => this.session()?.agencyId ?? null);
  readonly cityCode = computed(() => this.session()?.cityCode ?? null);
  readonly driverType = computed(() => this.session()?.driverType ?? null);
  readonly token = computed(() => this.session()?.token ?? null);

  constructor() {
    const savedToken = sessionStorage.getItem(STORAGE_KEY);
    if (savedToken) {
      this.start(savedToken);
    }
  }

  /** Returns false, and leaves no session, when the token is malformed or expired. */
  start(token: string): boolean {
    const session = parseToken(token);
    if (!session || isExpired(session)) {
      this.clear();
      return false;
    }
    sessionStorage.setItem(STORAGE_KEY, token);
    this.session.set(session);
    return true;
  }

  clear(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
  }

  // A method, not a signal: the answer changes with time, without any signal changing.
  isActive(): boolean {
    const session = this.session();
    return session !== null && !isExpired(session);
  }
}

function isExpired(session: Session): boolean {
  return session.expiresAt <= Date.now();
}
