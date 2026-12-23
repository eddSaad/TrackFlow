import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PASSWORD_CODE_URL, PASSWORD_RESET_URL } from '../../../core/auth/auth-api';
import { authInterceptor } from '../../../core/auth/auth.interceptor';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { SessionStore } from '../../../core/auth/session-store';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { SetPassword } from './set-password';

const EMAIL = 'sara@example.com';
const CODE = '012345';
const PASSWORD = 'long-enough';
const en = TRANSLATIONS.en;

describe('SetPassword', () => {
  let fixture: ComponentFixture<SetPassword>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] });
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [SetPassword, translationsForTests()],
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(SessionStore).start(fakeToken());
    fixture = TestBed.createComponent(SetPassword);
    page = fixture.nativeElement as HTMLElement;
    backend = TestBed.inject(HttpTestingController);
    await settle();
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
  });

  async function settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
  }

  function fill(id: string, value: string): void {
    const field = page.querySelector<HTMLInputElement>(`#${id}`)!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  const title = () => page.querySelector('h1')?.textContent;
  const alert = () => page.querySelector('[role=alert]')?.textContent;
  const button = (text: string) =>
    [...page.querySelectorAll('button')].find((item) => item.textContent?.includes(text))!;

  async function click(text: string): Promise<void> {
    button(text).click();
    await settle();
  }

  async function submitEmail(email = EMAIL): Promise<void> {
    fill('email', email);
    await click(en.setPassword.send);
  }

  async function askCode(email = EMAIL): Promise<void> {
    await submitEmail(email);
    backend.expectOne(PASSWORD_CODE_URL).flush(null, { status: 204, statusText: 'No Content' });
    await settle();
  }

  async function savePassword(code = CODE, password = PASSWORD): Promise<void> {
    fill('code', code);
    fill('new-password', password);
    await click(en.setPassword.save);
  }

  async function wait(seconds: number): Promise<void> {
    vi.advanceTimersByTime(seconds * 1000);
    await settle();
  }

  it('sets the password, without a token, then offers to log in', async () => {
    await submitEmail();
    const codeCall = backend.expectOne(PASSWORD_CODE_URL);
    expect(codeCall.request.body).toEqual({ email: EMAIL });
    expect(codeCall.request.headers.has('Authorization')).toBe(false);
    codeCall.flush(null, { status: 204, statusText: 'No Content' });
    await settle();
    expect(page.textContent).toContain(en.setPassword.codeText);
    expect(page.textContent).toContain(EMAIL);

    await savePassword();
    const resetCall = backend.expectOne(PASSWORD_RESET_URL);
    // The code stays a text: as a number, it would lose its first 0.
    expect(resetCall.request.body).toEqual({ email: EMAIL, code: CODE, newPassword: PASSWORD });
    expect(resetCall.request.headers.has('Authorization')).toBe(false);
    resetCall.flush(null, { status: 204, statusText: 'No Content' });
    await settle();

    expect(title()).toBe(en.setPassword.doneTitle);
    expect(page.querySelector('a.button')?.getAttribute('href')).toBe('/login');
  });

  it('on a 400, says that the code does not work and keeps the page open', async () => {
    await askCode();
    await savePassword();
    backend
      .expectOne(PASSWORD_RESET_URL)
      .flush({ message: 'backend text' }, { status: 400, statusText: 'Bad Request' });
    await settle();

    expect(alert()).toContain(en.setPassword.refused.title);
    expect(page.textContent).not.toContain('backend text');
    expect(button(en.setPassword.save).disabled).toBe(false);
  });

  it.each([
    ['code', '12345', PASSWORD, en.validation.code],
    ['code', '12345a', PASSWORD, en.validation.code],
    ['code', '', PASSWORD, en.validation.required],
    ['new-password', CODE, '1234567', en.validation.passwordTooShort],
    ['new-password', CODE, 'a'.repeat(73), en.validation.passwordTooLong],
    ['new-password', CODE, 'é'.repeat(37), en.validation.passwordTooLong],
  ])('refuses in %s: code "%s", password "%s"', async (field, code, password, message) => {
    await askCode();
    await savePassword(code, password);

    expect(page.querySelector(`#${field}-error`)?.textContent).toBe(message);
    backend.expectNone(PASSWORD_RESET_URL);
  });

  it.each(['a'.repeat(72), 'é'.repeat(36)])('accepts 72 bytes: "%s"', async (password) => {
    await askCode();
    await savePassword(CODE, password);

    backend.expectOne(PASSWORD_RESET_URL);
  });

  it('waits 60 seconds before a new code, and shows the time left', async () => {
    await askCode();
    const again = () => button(en.setPassword.again);
    expect(again().disabled).toBe(true);
    expect(again().textContent).toContain('60');

    await wait(45);
    expect(again().textContent).toContain('15');
    expect(again().disabled).toBe(true);

    await wait(15);
    expect(again().disabled).toBe(false);

    fill('code', CODE);
    again().click();
    again().click();
    backend.expectOne(PASSWORD_CODE_URL).flush(null, { status: 204, statusText: 'No Content' });
    await settle();
    expect(page.querySelector('[role=status]')?.textContent).toContain(en.setPassword.sentAgain);
    expect(page.querySelector<HTMLInputElement>('#code')!.value).toBe('');
    expect(again().disabled).toBe(true);
  });

  it('goes back to the email, and does not ask twice for the same one within 60 seconds', async () => {
    await askCode();
    await click(en.setPassword.changeEmail);
    expect(title()).toBe(en.setPassword.title);

    await submitEmail();
    backend.expectNone(PASSWORD_CODE_URL);
    expect(title()).toBe(en.setPassword.codeTitle);
    expect(button(en.setPassword.again).disabled).toBe(true);

    await click(en.setPassword.changeEmail);
    await askCode('other@example.com');
    expect(page.textContent).toContain('other@example.com');
  });

  it('stays on the email when the service is unavailable', async () => {
    await submitEmail();
    backend
      .expectOne(PASSWORD_CODE_URL)
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await settle();

    expect(alert()).toContain(en.apiErrors.unavailable.title);
    expect(page.querySelector<HTMLInputElement>('#email')!.value).toBe(EMAIL);
  });

  it('shows and hides the password', async () => {
    await askCode();
    const type = () => page.querySelector<HTMLInputElement>('#new-password')!.type;
    expect(type()).toBe('password');

    await click(en.login.show);
    expect(type()).toBe('text');
    await click(en.login.hide);
    expect(type()).toBe('password');
  });
});
