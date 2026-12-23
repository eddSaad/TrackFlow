import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { TranslocoTestingModule } from '@jsverse/transloco';
import en from '../../../../../public/i18n/en.json';
import { LOGIN_URL } from '../../../core/auth/auth-api';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { Login } from './login';

describe('Login', () => {
  let fixture: ComponentFixture<Login>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(async () => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [
        Login,
        TranslocoTestingModule.forRoot({
          langs: { en },
          translocoConfig: { availableLangs: ['en'], defaultLang: 'en' },
          preloadLangs: true,
        }),
      ],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Login);
    page = fixture.nativeElement as HTMLElement;
    backend = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  afterEach(() => backend.verify());

  function fill(id: string, value: string): void {
    const field = page.querySelector<HTMLInputElement>(`#${id}`)!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  function submitButton(): HTMLButtonElement {
    return page.querySelector<HTMLButtonElement>('button[type=submit]')!;
  }

  async function submit(email: string, password: string): Promise<void> {
    fill('email', email);
    fill('password', password);
    submitButton().click();
    await fixture.whenStable();
  }

  async function settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
  }

  it.each([
    [401, en.login.errors.badCredentials],
    [400, en.login.errors.badCredentials],
    [503, en.login.errors.unavailable],
    [500, en.login.errors.unexpected],
  ])('shows the right message on a %i', async (status, message) => {
    await submit('user@example.com', 'any-password');
    backend
      .expectOne(LOGIN_URL)
      .flush({ message: 'backend text' }, { status, statusText: 'Error' });
    await settle();

    expect(page.querySelector('[role=alert]')?.textContent?.trim()).toBe(message);
    expect(page.textContent).not.toContain('backend text');
    expect(submitButton().disabled).toBe(false);
  });

  it.each([
    ['ADMIN', '/admin'],
    ['AGENT', '/agent'],
    ['CUSTOMER', '/customer'],
    ['DISPATCHER', '/dispatcher'],
    ['DELIVERY_PERSON', '/driver'],
  ])('sends %s to %s', async (role, path) => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);

    await submit('user@example.com', 'any-password');
    const call = backend.expectOne(LOGIN_URL);
    call.flush({ accessToken: fakeToken({ roles: [role] }) });
    await settle();

    expect(call.request.body).toEqual({ email: 'user@example.com', password: 'any-password' });
    expect(navigate).toHaveBeenCalledWith(path);
  });

  it('is disabled and shows a loading state while the request runs', async () => {
    await submit('user@example.com', 'any-password');

    expect(submitButton().disabled).toBe(true);
    expect(submitButton().textContent).toContain(en.login.submitting);

    backend.expectOne(LOGIN_URL).flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();
  });

  it.each([
    ['', 'any-password', 'email', en.login.errors.emailRequired],
    ['not-an-email', 'any-password', 'email', en.login.errors.emailInvalid],
    ['user@example.com', '', 'password', en.login.errors.passwordRequired],
  ])('refuses email "%s" with password "%s"', async (email, password, field, message) => {
    await submit(email, password);

    const input = page.querySelector(`#${field}`)!;
    const error = page.querySelector(`#${input.getAttribute('aria-describedby')}`);
    expect(error?.textContent?.trim()).toBe(message);
    backend.expectNone(LOGIN_URL);
  });
});
