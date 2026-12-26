import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { fakeToken } from './core/auth/fake-token.testing';
import { SessionStore } from './core/auth/session-store';
import { translationsForTests } from './core/i18n/translations.testing';

describe('routes of the employees', () => {
  async function open(url: string, role?: string, driverType?: string): Promise<string> {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [translationsForTests()],
      providers: [provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    if (role) {
      TestBed.inject(SessionStore).start(fakeToken({ roles: [role], cityCode: 'MAR', driverType }));
    }
    await RouterTestingHarness.create(url);
    return TestBed.inject(Router).url;
  }

  it.each([
    ['DISPATCHER', '/dispatcher', '/dispatcher/rounds'],
    ['DISPATCHER', '/dispatcher/arrivals', '/dispatcher/arrivals'],
    ['DISPATCHER', '/dispatcher/trips', '/dispatcher/trips'],
    ['DISPATCHER', '/dispatcher/homes', '/dispatcher/homes'],
    ['AGENT', '/agent/desk', '/agent/desk'],
    ['AGENT', '/agent/cash', '/agent/cash'],
  ])('%s opens %s', async (role, url, expected) => {
    expect(await open(url, role)).toBe(expected);
  });

  it.each([
    ['AGENT', '/dispatcher/rounds', '/agent/shipments/new'],
    ['AGENT', '/dispatcher/arrivals', '/agent/shipments/new'],
    ['ADMIN', '/dispatcher/trips', '/admin/agencies'],
    ['AGENT', '/dispatcher/homes', '/agent/shipments/new'],
    ['ADMIN', '/dispatcher/homes', '/admin/agencies'],
    ['CUSTOMER', '/dispatcher/homes', '/customer'],
    ['DELIVERY_PERSON', '/dispatcher/homes', '/driver/log-in-again'],
    ['CUSTOMER', '/dispatcher', '/customer'],
    ['DELIVERY_PERSON', '/dispatcher', '/driver/log-in-again'],
    ['DISPATCHER', '/agent/desk', '/dispatcher/rounds'],
    ['ADMIN', '/agent/desk', '/admin/agencies'],
    ['DISPATCHER', '/agent/cash', '/dispatcher/rounds'],
    ['CUSTOMER', '/agent/desk', '/customer'],
    ['DELIVERY_PERSON', '/agent/desk', '/driver/log-in-again'],
    ['DISPATCHER', '/driver/deliveries', '/dispatcher/rounds'],
    ['CUSTOMER', '/driver', '/customer'],
  ])('%s cannot open %s', async (role, url, home) => {
    expect(await open(url, role)).toBe(home);
  });

  it.each([
    ['MOTORBIKE', '/driver', '/driver/deliveries'],
    ['MOTORBIKE', '/driver/deliveries/TF-1', '/driver/deliveries/TF-1'],
    ['MOTORBIKE', '/driver/round', '/driver/deliveries'],
    ['MOTORBIKE', '/driver/trip', '/driver/deliveries'],
    ['MOTORBIKE', '/driver/log-in-again', '/driver/deliveries'],
    ['VAN', '/driver', '/driver/round'],
    ['VAN', '/driver/deliveries', '/driver/deliveries'],
    ['VAN', '/driver/trip', '/driver/round'],
    ['INTERCITY', '/driver', '/driver/trip'],
    ['INTERCITY', '/driver/deliveries/TF-1', '/driver/trip'],
    ['INTERCITY', '/driver/unknown', '/driver/trip'],
    [undefined, '/driver/deliveries', '/driver/log-in-again'],
  ])('a driver of type %s who opens %s sees %s', async (driverType, url, expected) => {
    expect(await open(url, 'DELIVERY_PERSON', driverType)).toBe(expected);
  });

  it.each(['/dispatcher/rounds', '/dispatcher/homes', '/agent/desk', '/driver/deliveries'])(
    '%s needs a session',
    async (url) => {
      expect(await open(url)).toBe('/login');
    },
  );
});
