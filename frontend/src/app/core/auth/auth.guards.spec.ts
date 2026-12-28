import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { loggedInGuard, roleGuard } from './auth.guards';
import { fakeToken } from './fake-token.testing';
import { SessionStore } from './session-store';

@Component({ template: '' })
class Page {}

describe('auth guards', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'login', component: Page },
          { path: 'agent', component: Page, canActivate: [loggedInGuard, roleGuard('AGENT')] },
          { path: 'admin', component: Page, canActivate: [loggedInGuard, roleGuard('ADMIN')] },
        ]),
      ],
    });
  });

  async function urlAfterOpening(path: string): Promise<string> {
    await RouterTestingHarness.create(path);
    return TestBed.inject(Router).url;
  }

  it('allows the right role', async () => {
    TestBed.inject(SessionStore).start(fakeToken({ roles: ['AGENT'] }));

    expect(await urlAfterOpening('/agent')).toBe('/agent');
  });

  it('sends the wrong role back to its own page', async () => {
    TestBed.inject(SessionStore).start(fakeToken({ roles: ['AGENT'] }));

    expect(await urlAfterOpening('/admin')).toBe('/agent');
  });

  it('sends visitors without a session to login', async () => {
    expect(await urlAfterOpening('/agent')).toBe('/login?returnUrl=%2Fagent');
  });
});
