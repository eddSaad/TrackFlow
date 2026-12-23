import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { FAKE_NUMBER, fakeShipment } from '../../../core/shipments/shipment.testing';
import { NewShipmentPage } from './new-shipment';

const URL = '/v1/api/shipment/agent/add-shipment';
const en = TRANSLATIONS.en;

const VALID: Record<string, string> = {
  'id-number': 'CL200001',
  'first-name': 'Omar',
  'last-name': 'Client',
  phone: '+212600000002',
  email: 'client@example.com',
  origin: 'Marrakech',
  destination: 'Casablanca',
  'pickup-date': '2026-12-23',
  weight: '2.5',
};

describe('NewShipmentPage', () => {
  let fixture: ComponentFixture<NewShipmentPage>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(async () => {
    // Half past midnight in local time: in Morocco, the UTC day is still 22 December.
    vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 23, 0, 30) });
    TestBed.configureTestingModule({
      imports: [NewShipmentPage, translationsForTests()],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(NewShipmentPage);
    page = fixture.nativeElement as HTMLElement;
    backend = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
  });

  function field(id: string): HTMLInputElement {
    return page.querySelector<HTMLInputElement>(`#${id}`)!;
  }

  function fill(values: Record<string, string>): void {
    for (const [id, value] of Object.entries(values)) {
      field(id).value = value;
      field(id).dispatchEvent(new Event('input'));
    }
  }

  function submitButton(): HTMLButtonElement {
    return page.querySelector<HTMLButtonElement>('button[type=submit]')!;
  }

  async function submit(values: Record<string, string>): Promise<void> {
    fill(values);
    submitButton().click();
    await fixture.whenStable();
  }

  async function settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
  }

  const required = en.validation.required;
  const max = (length: number) => en.validation.maxLength.replace('{{max}}', String(length));

  it.each([
    ['origin', '', required],
    ['origin', '   ', required],
    ['origin', 'a'.repeat(256), max(255)],
    ['destination', '', required],
    ['destination', 'a'.repeat(256), max(255)],
    ['pickup-date', '', required],
    ['pickup-date', '2026-12-22', en.validation.pastDate],
    ['weight', '', required],
    ['weight', '0', en.validation.notPositive],
    ['pickup-date', '20266-12-23', en.validation.invalid],
    ['weight', '-1', en.validation.notPositive],
    ['id-number', '', required],
    ['id-number', 'a'.repeat(31), max(30)],
    ['first-name', '', required],
    ['first-name', 'a'.repeat(101), max(100)],
    ['last-name', '', required],
    ['last-name', 'a'.repeat(101), max(100)],
    ['phone', '', required],
    ['phone', '1'.repeat(21), max(20)],
    ['email', 'not-an-email', en.validation.email],
    ['email', `a@${'b.'.repeat(126)}com`, max(255)],
  ])('refuses %s = "%s"', async (id, value, message) => {
    await submit({ ...VALID, [id]: value });

    const error = page.querySelector(`#${id}-error`);
    expect(error?.textContent).toBe(message);
    expect(field(id).getAttribute('aria-describedby')).toContain(`${id}-error`);
    expect(page.querySelectorAll('.field__error')).toHaveLength(1);
    backend.expectNone(URL);
  });

  it('accepts the longest values and today in local time', async () => {
    await submit({
      ...VALID,
      origin: 'a'.repeat(255),
      destination: 'a'.repeat(255),
      'id-number': 'a'.repeat(30),
      'first-name': 'a'.repeat(100),
      'last-name': 'a'.repeat(100),
      phone: '1'.repeat(20),
      weight: '0.1',
    });

    backend.expectOne(URL).flush(fakeShipment());
  });

  it('sends the body that the backend expects', async () => {
    field('id-type').value = 'PASSPORT';
    field('id-type').dispatchEvent(new Event('input'));
    await submit(VALID);

    const { request } = backend.expectOne(URL);
    expect(request.method).toBe('POST');
    expect(request.body).toEqual({
      originAddress: 'Marrakech',
      destinationAddress: 'Casablanca',
      pickupDate: '2026-12-23',
      weightKg: 2.5,
      customerDTO: {
        idType: 'PASSPORT',
        idNumber: 'CL200001',
        firstName: 'Omar',
        lastName: 'Client',
        phone: '+212600000002',
        email: 'client@example.com',
      },
    });
  });

  it('sends null for an empty email', async () => {
    await submit({ ...VALID, email: '' });

    const body = backend.expectOne(URL).request.body as { customerDTO: { email: unknown } };
    expect(body.customerDTO.email).toBeNull();
  });

  it('sends one request on a double click', async () => {
    fill(VALID);
    submitButton().click();
    submitButton().click();
    await fixture.whenStable();

    expect(submitButton().disabled).toBe(true);
    backend.expectOne(URL).flush(fakeShipment());
  });

  it('updates the summary while typing', async () => {
    fill({ origin: 'Rabat', 'first-name': 'Sara', 'pickup-date': '2026-12-24', weight: '3' });
    await fixture.whenStable();

    const summary = page.querySelector('app-shipment-summary')!.textContent;
    for (const text of ['Rabat', 'Sara', '24 December 2026', '3 kg']) {
      expect(summary).toContain(text);
    }
  });

  it.each([
    [400, en.apiErrors.invalid.title],
    [409, en.apiErrors.unexpected.title],
    [500, en.apiErrors.unexpected.title],
    [503, en.apiErrors.unavailable.title],
  ])('on a %i, shows a message and keeps what was typed', async (status, title) => {
    await submit(VALID);
    backend.expectOne(URL).flush({ message: 'backend text' }, { status, statusText: 'Error' });
    await settle();

    const alert = page.querySelector('[role=alert]');
    expect(alert?.textContent).toContain(title);
    expect(page.textContent).not.toContain('backend text');
    for (const [id, value] of Object.entries(VALID)) {
      expect(field(id).value).toBe(value);
    }
    expect(submitButton().disabled).toBe(false);
  });

  it('shows the tracking number, copies it, then starts again with an empty form', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    vi.stubGlobal('navigator', { ...navigator, clipboard: { writeText } });
    await submit(VALID);
    backend.expectOne(URL).flush(fakeShipment());
    await settle();

    const created = page.querySelector('app-shipment-created')!;
    expect(created.textContent).toContain(FAKE_NUMBER);
    expect(created.querySelector('a')?.getAttribute('href')).toBe(
      `/agent/shipments/${FAKE_NUMBER}`,
    );

    const [copy, another] = created.querySelectorAll('button');
    copy.click();
    await settle();
    expect(writeText).toHaveBeenCalledWith(FAKE_NUMBER);
    expect(created.textContent).toContain(en.agent.created.copied);
    vi.unstubAllGlobals();

    another.click();
    await fixture.whenStable();
    expect(Object.keys(VALID).every((id) => field(id).value === '')).toBe(true);
    expect(page.querySelector('.field__error')).toBeNull();
  });
});
