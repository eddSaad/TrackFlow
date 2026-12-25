import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { SessionStore } from './session-store';

/** What the log out buttons do. To call where dependencies can be injected. */
export function injectLogOut(): () => void {
  const session = inject(SessionStore);
  const router = inject(Router);
  return () => {
    session.clear();
    void router.navigateByUrl('/login');
  };
}
