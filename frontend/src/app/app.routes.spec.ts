import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { fakeToken } from './core/auth/fake-token.testing';
import { SessionStore } from './core/auth/session-store';
import { translationsForTests } from './core/i18n/translations.testing';

describe('routes of the warehouse', () => {
  async function open(url: string, role?: string): Promise<string> {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [translationsForTests()],
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    if (role) {
      TestBed.inject(SessionStore).start(fakeToken({ roles: [role], cityCode: 'MAR' }));
    }
    await RouterTestingHarness.create(url);
    return TestBed.inject(Router).url;
  }

  it.each([
    ['DISPATCHER', '/dispatcher', '/dispatcher/rounds'],
    ['DISPATCHER', '/dispatcher/arrivals', '/dispatcher/arrivals'],
    ['DISPATCHER', '/dispatcher/trips', '/dispatcher/trips'],
    ['AGENT', '/agent/desk', '/agent/desk'],
  ])('%s opens %s', async (role, url, expected) => {
    expect(await open(url, role)).toBe(expected);
  });

  it.each([
    ['AGENT', '/dispatcher/rounds', '/agent/shipments/new'],
    ['AGENT', '/dispatcher/arrivals', '/agent/shipments/new'],
    ['ADMIN', '/dispatcher/trips', '/admin/agencies'],
    ['CUSTOMER', '/dispatcher', '/customer'],
    ['DELIVERY_PERSON', '/dispatcher', '/driver'],
    ['DISPATCHER', '/agent/desk', '/dispatcher/rounds'],
    ['ADMIN', '/agent/desk', '/admin/agencies'],
    ['CUSTOMER', '/agent/desk', '/customer'],
    ['DELIVERY_PERSON', '/agent/desk', '/driver'],
  ])('%s cannot open %s', async (role, url, home) => {
    expect(await open(url, role)).toBe(home);
  });

  it.each(['/dispatcher/rounds', '/agent/desk'])('%s needs a session', async (url) => {
    expect(await open(url)).toBe('/login');
  });
});
