import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { routes } from '../../../app.routes';
import { LOGIN_URL } from '../../../core/auth/auth-api';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { SessionStore } from '../../../core/auth/session-store';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { PageForTests } from '../../../shared/testing/page.testing';

const en = TRANSLATIONS.en;
const PARCEL = '/customer/shipments/TF-20261227-4ECD94A2';

describe('return after the login', () => {
  beforeEach(() => sessionStorage.clear());

  const url = () => TestBed.inject(Router).url;

  async function logIn(page: PageForTests): Promise<void> {
    await page.fill({ email: 'sara@example.com', password: 'a-test-password' });
    page.element.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    await page.settle();
    await page.answer('POST', LOGIN_URL, { accessToken: fakeToken({ roles: ['CUSTOMER'] }) });
    await vi.waitFor(() => expect(url()).not.toContain('/login'));
  }

  it('opens the page that asked for the login', async () => {
    const page = await PageForTests.open(PARCEL, routes);
    expect(url()).toContain('/login');

    await logIn(page);

    expect(url()).toBe(PARCEL);
  });

  it('comes back when the session ended on a page', async () => {
    sessionStorage.setItem('trackflow.token', fakeToken({ roles: ['CUSTOMER'] }));
    const list = '/customer/shipments?group=DELIVERED&page=2';
    const page = await PageForTests.open(list, routes);
    expect(TestBed.inject(SessionStore).isActive()).toBe(true);
    await page.backend
      .expectOne((call) => call.url === '/v1/api/shipment/client')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await vi.waitFor(() => expect(url()).toContain('/login'));
    await page.settle();
    expect(page.element.textContent).toContain(en.login.sessionEnded);

    await logIn(page);

    expect(url()).toBe(list);
  });

  it.each(['//evil.com', 'https://evil.com', '/admin'])('never opens %s', async (address) => {
    const page = await PageForTests.open(`/login?returnUrl=${encodeURIComponent(address)}`, routes);

    await logIn(page);

    expect(url()).toBe('/customer/shipments');
  });

  it('has a link to follow a parcel without an account', async () => {
    const page = await PageForTests.open('/login', routes);

    expect(page.element.querySelector('a[href="/track"]')?.textContent).toBe(en.login.track);
  });
});
