import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { REGISTRATION_URL } from '../../../core/auth/registration-api';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { PageForTests } from '../../../shared/testing/page.testing';
import { Activate } from './activate';

const ID = 'AB123456';
const EMAIL = 'sara@example.com';
const CODE = '012345';
const PASSWORD = 'long-enough';
const ENDED = { message: 'Registration session is invalid or expired' };
const en = TRANSLATIONS.en;
const texts = en.activate;

describe('Activate', () => {
  let page: PageForTests;

  beforeEach(async () => {
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] });
    sessionStorage.clear();
    sessionStorage.setItem('trackflow.token', fakeToken()); // an old session must not matter
    page = await PageForTests.open('/activate', [{ path: 'activate', component: Activate }]);
  });

  afterEach(() => {
    page.backend.verify();
    vi.useRealTimers();
  });

  const title = () => page.element.querySelector('h1')?.textContent?.trim();
  const current = () => page.element.querySelector('[aria-current=step]')?.textContent;

  const start = async (body: object) => {
    await page.fill({ 'id-number': ID });
    await page.click(texts.continue);
    return page.answer('POST', `${REGISTRATION_URL}start`, body);
  };
  const found = () =>
    start({
      customerFound: true,
      registrationId: 'registration-1',
      contactOptions: [{ channel: 'EMAIL', masked: 's***@example.com' }],
    });
  const submitEmail = async (email = EMAIL) => {
    await page.fill({ email });
    await page.click(texts.contact.send);
  };
  const submitCode = async (code = CODE) => {
    await page.fill({ code });
    await page.click(texts.continue);
  };
  const submitPassword = async (password = PASSWORD) => {
    await page.fill({ 'new-password': password });
    await page.click(texts.password.save);
  };
  const accept = (call: string) => page.answer('POST', REGISTRATION_URL + call, null);
  const refuse = (call: string, status = 400, body = {}) =>
    page.fail('POST', REGISTRATION_URL + call, status, body);

  async function toCode(): Promise<void> {
    await found();
    await submitEmail();
    await accept('verify-contact');
  }

  async function toPassword(): Promise<void> {
    await toCode();
    await submitCode();
    await accept('verify-code');
  }

  async function wait(seconds: number): Promise<void> {
    vi.advanceTimersByTime(seconds * 1000);
    await page.settle();
  }

  it('activates the account in four steps, and keeps nothing in the browser', async () => {
    const calls = [];
    expect(current()).toContain(texts.steps.identity);
    expect(page.element.querySelectorAll('app-step-list li')).toHaveLength(4);

    calls.push(await found());
    expect(current()).toContain(texts.steps.contact);
    expect(title()).toBe(texts.contact.title);
    expect(document.activeElement).toBe(page.element.querySelector('h1'));
    expect(page.element.textContent).toContain('s***@example.com');

    await submitEmail();
    calls.push(await accept('verify-contact'));
    expect(current()).toContain(texts.steps.code);
    expect(document.activeElement).toBe(page.element.querySelector('h1'));

    await submitCode();
    calls.push(await accept('verify-code'));
    expect(current()).toContain(texts.steps.password);
    expect(document.activeElement).toBe(page.element.querySelector('h1'));

    await submitPassword();
    calls.push(await accept('complete'));
    expect(title()).toBe(texts.done.title);
    expect(document.activeElement).toBe(page.element.querySelector('h1'));
    expect(page.element.querySelector('a.button')?.getAttribute('href')).toBe('/login');

    const registrationId = 'registration-1';
    expect(calls.map(({ request }) => request.body)).toEqual([
      { idType: 'CIN', idNumber: ID },
      { registrationId, channel: 'EMAIL', value: EMAIL },
      { registrationId, code: CODE },
      { registrationId, email: EMAIL, password: PASSWORD },
    ]);
    expect(calls.some(({ request }) => request.headers.has('Authorization'))).toBe(false);
    const kept = JSON.stringify([{ ...sessionStorage }, { ...localStorage }, document.cookie]);
    for (const secret of [ID, EMAIL, CODE, PASSWORD, registrationId]) {
      expect(kept).not.toContain(secret);
    }
    expect(TestBed.inject(Router).url).toBe('/activate');
  });

  it('explains an unknown ID', async () => {
    await start({ customerFound: false, registrationId: null, contactOptions: [] });

    expect(page.alert).toContain(texts.notFound.title);
    expect(page.alert).toContain(texts.notFound.text);
    expect(current()).toContain(texts.steps.identity);
  });

  it('explains that the agency has no email', async () => {
    await start({ customerFound: true, registrationId: null, contactOptions: [] });

    expect(page.alert).toContain(texts.noEmail.title);
    expect(page.alert).toContain(texts.noEmail.text);
  });

  it('explains that there were too many activations', async () => {
    await page.fill({ 'id-number': ID });
    await page.click(texts.continue);
    await refuse('start', 429);

    expect(page.alert).toContain(texts.tooManyActivations.text);
  });

  it('needs an ID number', async () => {
    await page.click(texts.continue);

    expect(page.element.querySelector('#id-number-error')?.textContent).toBe(
      en.validation.required,
    );
  });

  it('stays on the email when it is wrong, then starts again after 5 wrong ones', async () => {
    await found();
    for (let tries = 1; tries <= 4; tries++) {
      await submitEmail('other@example.com');
      await refuse('verify-contact');
      expect(page.alert).toContain(texts.contact.wrong.title);
    }

    await submitEmail('other@example.com');
    await refuse('verify-contact');

    expect(title()).toBe(texts.identity.title);
    expect(page.alert).toContain(texts.restart.tooManyTries.title);
    expect(document.activeElement).toBe(page.element.querySelector('h1'));
  });

  it('stays on the code when it is wrong, then starts again after 5 wrong ones', async () => {
    await toCode();
    for (let tries = 1; tries <= 4; tries++) {
      await submitCode();
      await refuse('verify-code');
      expect(page.alert).toContain(texts.code.wrong.title);
    }

    await submitCode();
    await refuse('verify-code');

    expect(page.alert).toContain(texts.restart.tooManyTries.title);
    expect(page.value('id-number')).toBe('');
  });

  it('waits 60 seconds before a new code, and sends 3 at most', async () => {
    const again = () => page.element.querySelector<HTMLButtonElement>('app-send-again button')!;
    await toCode();
    expect(again().disabled).toBe(true);
    expect(again().textContent).toContain('60');

    for (let sent = 2; sent <= 3; sent++) {
      await wait(59);
      expect(again().disabled).toBe(true);
      await wait(1);
      await page.click(en.setPassword.again);
      await accept('resend-code');
      expect(page.success).toBe(texts.code.sentAgain);
    }

    expect(again()).toBeNull();
    expect(page.element.textContent).toContain(texts.code.noMore);
    await page.click(texts.startAgain);
    expect(title()).toBe(texts.identity.title);
    expect(page.alert).toBeUndefined();
  });

  it('explains that the backend refuses another code', async () => {
    await toCode();
    await wait(60);
    await page.click(en.setPassword.again);
    await refuse('resend-code', 429);

    expect(page.alert).toContain(texts.code.tooMany.title);
    expect(current()).toContain(texts.steps.code);
  });

  it('starts again when the session ended, on each step', async () => {
    await found();
    await submitEmail();
    page
      .request('POST', `${REGISTRATION_URL}verify-contact`)
      .flush(ENDED, { status: 400, statusText: 'Bad Request' });
    await page.settle();
    expect(page.alert).toContain(texts.restart.ended.title);

    await toCode();
    await submitCode();
    await refuse('verify-code', 400, ENDED);
    expect(page.alert).toContain(texts.restart.ended.title);

    await toPassword();
    await submitPassword();
    await refuse('complete', 400, ENDED);
    expect(page.alert).toContain(texts.restart.ended.title);
    expect(current()).toContain(texts.steps.identity);
  });

  it.each([
    ['', en.validation.required],
    ['1234567', en.validation.passwordTooShort],
    ['é'.repeat(37), en.validation.passwordTooLong],
  ])('refuses the password "%s", as on the password page', async (password, message) => {
    await toPassword();
    await submitPassword(password);

    expect(page.element.querySelector('#new-password-error')?.textContent).toBe(message);
  });

  it('explains that the email already has an account', async () => {
    await toPassword();
    await submitPassword();
    await refuse('complete', 409);

    expect(page.alert).toContain(texts.password.emailInUse.title);
  });

  it('keeps what was typed when the service is unavailable', async () => {
    await found();
    await submitEmail();
    await refuse('verify-contact', 503);

    expect(page.alert).toContain(en.apiErrors.unavailable.title);
    expect(page.value('email')).toBe(EMAIL);
  });
});
