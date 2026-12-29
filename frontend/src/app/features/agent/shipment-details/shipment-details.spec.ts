import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LanguageService } from '../../../core/i18n/language.service';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES } from '../../../core/network/network.testing';
import { Shipment, ShipmentStatus, TrackingEvent } from '../../../core/shipments/shipment.models';
import { Settlement } from '../../../core/shipments/settlement';
import { DeliveryTry } from '../../../core/shipments/delivery.models';
import { Call } from '../../../core/shipments/call.models';
import {
  FAKE_NUMBER,
  FAKE_QUOTE,
  fakeCall,
  fakeEvent,
  fakeShipment,
  REFUND,
  RETURN_FEE,
} from '../../../core/shipments/shipment.testing';
import { textOf } from '../../../shared/testing/page.testing';
import { installDialogForTests } from '../../../shared/ui/dialog/dialog.testing';
import { ShipmentDetails } from './shipment-details';

const SHIPMENT_URL = `/v1/api/shipment/agent/${FAKE_NUMBER}`;
const CANCEL_URL = `${SHIPMENT_URL}/cancel`;
const CALLS_URL = `${SHIPMENT_URL}/calls`;
const CITIES_URL = '/v1/api/network/cities';
const HISTORY_URL = `/v1/api/tracking/agent/shipment-historique/${FAKE_NUMBER}`;
const en = TRANSLATIONS.en;
const RECEIVED = fakeEvent('RECEIVED_AT_AGENCY');
const ABSENT: DeliveryTry = {
  driverName: 'Mounir Moto',
  takenAt: '2026-12-24T09:00:00Z',
  finishedAt: '2026-12-24T10:00:00Z',
  result: 'FAILED',
  reason: 'ABSENT',
  receivedBy: null,
  receivedByName: null,
};
const CANCELED = fakeEvent('CANCELED', 'RECEIVED_AT_AGENCY');

describe('ShipmentDetails', () => {
  let fixture: ComponentFixture<ShipmentDetails>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(async () => {
    // Only the polling uses setInterval: Angular keeps its real timers.
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    localStorage.clear();
    installDialogForTests();
    TestBed.configureTestingModule({
      imports: [ShipmentDetails, translationsForTests()],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(ShipmentDetails);
    fixture.componentRef.setInput('trackingNumber', FAKE_NUMBER);
    page = fixture.nativeElement as HTMLElement;
    backend = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    await settle();
    backend.expectOne(CITIES_URL).flush(FAKE_CITIES);
    await settle();
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
  });

  async function settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    fixture.detectChanges();
  }

  async function answerShipment(
    status: ShipmentStatus,
    changes: Partial<Shipment> = {},
    calls: Call[] = [],
  ): Promise<void> {
    backend.expectOne(SHIPMENT_URL).flush(fakeShipment(status, changes));
    await settle();
    // Loaded with the first answer only: a reload of the shipment keeps the calls.
    for (const request of backend.match({ method: 'GET', url: CALLS_URL })) {
      request.flush(calls);
    }
    await settle();
  }

  async function answerHistory(events: TrackingEvent[]): Promise<void> {
    backend.expectOne(HISTORY_URL).flush(events);
    await settle();
  }

  async function fail(url: string, status: number, details: object = {}): Promise<void> {
    backend
      .expectOne(url)
      .flush({ message: 'backend text', ...details }, { status, statusText: 'Error' });
    await settle();
    expect(page.textContent).not.toContain('backend text');
  }

  async function open(status: ShipmentStatus, events = [RECEIVED]): Promise<void> {
    await answerShipment(status);
    await answerHistory(events);
  }

  async function wait(milliseconds: number): Promise<void> {
    vi.advanceTimersByTime(milliseconds);
    await settle();
  }

  async function click(button: Element | null): Promise<void> {
    (button as HTMLButtonElement).click();
    await settle();
  }

  const dialog = () => page.querySelector('dialog');
  const button = (label: string, root: Element = page) =>
    [...root.querySelectorAll('button')].find((item) => item.textContent?.trim() === label) ?? null;
  const cancelButton = () =>
    button(en.agent.cancel.action, page.querySelector('app-shipment-actions')!);
  const actions = () => page.querySelector('app-shipment-actions')?.textContent;
  const badge = () => page.querySelector('app-status-badge')?.textContent?.trim();
  const history = () => page.querySelector('app-history-card')!;
  const rows = () =>
    [...history().querySelectorAll('tbody th')].map((cell) => cell.textContent?.trim());

  async function confirmCancel(): Promise<void> {
    await click(cancelButton());
    await click(button(en.agent.cancel.action, dialog()!));
  }

  async function cancelShipment(): Promise<void> {
    await confirmCancel();
    backend.expectOne(CANCEL_URL).flush(fakeShipment('CANCELED'));
    await settle();
  }

  describe('details', () => {
    const card = () => page.querySelector('app-details-card')!.textContent;

    it('shows everything about the shipment', async () => {
      await open('RECEIVED_AT_AGENCY');

      for (const value of [
        'Omar Client',
        '+212600000002',
        'Hind Recipient',
        '+212600000003',
        'hind@example.com',
        'Guéliz, Marrakech',
        'Maârif, Casablanca',
        en.deliveryModes.HOME.label,
        '12 rue des Tests',
        'Monday, 28 December 2026',
        '12 kg',
        '285 km',
        '25 MAD',
        '10 MAD',
        '21 MAD',
        '20 MAD',
        '76 MAD',
      ]) {
        expect(card()).toContain(value);
      }
    });

    it('shows no street and no email when there is none', async () => {
      await answerShipment('RECEIVED_AT_AGENCY', {
        deliveryMode: 'AGENCY',
        streetAddress: null,
        recipient: { name: 'Hind Recipient', phone: '+212600000003', email: null },
      });
      await answerHistory([RECEIVED]);

      expect(card()).toContain(en.deliveryModes.AGENCY.label);
      expect(card()).not.toContain('null');
    });
  });

  describe('actions', () => {
    it('says that there is nothing more to do once the parcel is delivered', async () => {
      await open('DELIVERED');

      expect(actions()).toContain(en.agent.next.DELIVERED);
      expect(cancelButton()).toBeNull();
    });

    it.each(['RECEIVED_AT_AGENCY', 'AT_ORIGIN_WAREHOUSE', 'READY_TO_COLLECT'] as const)(
      '%s without an allowed action offers nothing',
      async (status) => {
        await answerShipment(status, { allowedActions: [] });
        await answerHistory([RECEIVED]);

        expect(page.querySelector('app-shipment-actions .text')?.textContent?.trim()).toBeTruthy();
        expect(page.querySelector('app-shipment-actions button')).toBeNull();
      },
    );

    it('follows the backend, whatever the status is', async () => {
      await answerShipment('AT_ORIGIN_WAREHOUSE', { allowedActions: ['CANCEL'] });
      await answerHistory([RECEIVED]);

      expect(cancelButton()).not.toBeNull();
    });

    it('asks first, and can go back', async () => {
      await open('RECEIVED_AT_AGENCY');
      await click(cancelButton());
      expect(dialog()?.textContent).toContain(en.agent.cancel.text.REFUND);
      backend.expectNone(CANCEL_URL);

      await click(button(en.agent.cancel.back, dialog()!));
      expect(dialog()).toBeNull();
    });

    it('cancels once, then uses the answer without loading the shipment again', async () => {
      await open('RECEIVED_AT_AGENCY');
      await confirmCancel();
      button(en.agent.cancel.action, dialog()!)!.click();
      const request = backend.expectOne(CANCEL_URL);
      expect(request.request.method).toBe('POST');
      expect(request.request.body).toEqual({ refund: 76 });
      request.flush(fakeShipment('CANCELED'));
      await settle();

      backend.expectNone(SHIPMENT_URL);
      expect(dialog()).toBeNull();
      expect(badge()).toBe(en.statuses.CANCELED);
      expect(actions()).toContain(
        'The sender takes the parcel back at the agency Guéliz, Marrakech.',
      );
      expect(page.querySelector('app-success-message')?.textContent).toContain(
        'Give back 76 MAD when the sender takes the parcel.',
      );
    });
  });

  describe('actions with a dialog', () => {
    const READY: Partial<Shipment> = {
      lastDayToCollect: '2027-01-08',
      allowedActions: ['HAND_OVER', 'ADD_CALL'],
    };
    const box = () => dialog()!.querySelector<HTMLInputElement>('input[type=checkbox]')!;
    const successText = () => page.querySelector('app-success-message')?.textContent;

    it('hands over the parcel only when the ID card is checked', async () => {
      await answerShipment('READY_TO_COLLECT', READY);
      await answerHistory([fakeEvent('READY_TO_COLLECT')]);
      expect(actions()).toContain('until 8 January 2027');
      await click(button(en.agent.handOver.action));
      expect(dialog()?.textContent).toContain('Give the parcel to Hind Recipient?');
      expect(dialog()?.textContent).toContain('the name is Hind Recipient');

      await click(button(en.agent.handOver.action, dialog()!));
      backend.expectNone(`${SHIPMENT_URL}/hand-over`);
      expect(dialog()?.textContent).toContain(en.dialog.checkFirst);

      await click(box());
      expect(dialog()?.textContent).not.toContain(en.dialog.checkFirst);
      await click(button(en.agent.handOver.action, dialog()!));
      const request = backend.expectOne(`${SHIPMENT_URL}/hand-over`);
      expect(request.request.method).toBe('POST');
      request.flush(fakeShipment('DELIVERED'));
      await settle();

      expect(dialog()).toBeNull();
      expect(badge()).toBe(en.statuses.DELIVERED);
      expect(successText()).toContain(en.agent.handOver.done);
      await wait(2000);
      await answerHistory([fakeEvent('DELIVERED')]);
    });

    it('gives back the parcel, shows the date, and waits for no event', async () => {
      await answerShipment('RETURNED', {
        allowedActions: ['GIVE_BACK'],
        settlement: RETURN_FEE,
      });
      await answerHistory([fakeEvent('RETURNED')]);
      expect(actions()).toContain(en.agent.next.giveBack);
      await click(button(en.agent.giveBack.action));
      expect(dialog()?.textContent).toContain('the ID card of Omar Client');
      await click(box());
      await click(button(en.agent.giveBack.action, dialog()!));
      backend
        .expectOne(`${SHIPMENT_URL}/give-back`)
        .flush(fakeShipment('RETURNED', { givenBackAt: '2027-01-20T10:00:00Z' }));
      await settle();

      expect(actions()).toContain('The sender took the parcel back on 20 January 2027');
      expect(successText()).toContain('who paid 35 MAD');
      await wait(20000);
      backend.expectNone(HISTORY_URL);
    });

    it('sends back the parcel after the last day, without a box to tick', async () => {
      await answerShipment('READY_TO_COLLECT', {
        ...READY,
        allowedActions: ['HAND_OVER', 'SEND_BACK', 'ADD_CALL'],
      });
      await answerHistory([fakeEvent('READY_TO_COLLECT')]);
      expect(actions()).toContain('The last day to collect the parcel was 8 January 2027');
      await click(button(en.agent.sendBack.action));
      expect(box()).toBeNull();
      expect(dialog()?.textContent).toContain(en.agent.sendBack.text);
      await click(button(en.agent.sendBack.action, dialog()!));
      backend.expectOne(`${SHIPMENT_URL}/send-back`).flush(fakeShipment('RETURNING'));
      await settle();

      expect(badge()).toBe(en.statuses.RETURNING);
      await wait(2000);
      await answerHistory([fakeEvent('RETURNING')]);
    });

    it('explains a parcel for a home delivery at the warehouse', async () => {
      await open('AT_DESTINATION_WAREHOUSE', [fakeEvent('AT_DESTINATION_WAREHOUSE')]);

      expect(actions()).toContain(en.agent.next.homeDelivery);
    });

    it.each<[ShipmentStatus, Partial<Shipment>, string]>([
      ['OUT_FOR_DELIVERY', {}, en.agent.next.OUT_FOR_DELIVERY],
      ['DELIVERY_FAILED', { tries: [ABSENT] }, en.agent.next.failed.tryAgain],
      ['DELIVERY_FAILED', { addressToCorrect: true }, en.agent.next.failed.addressToCorrect],
      ['DELIVERY_FAILED', { goesToAgency: true }, 'Then it goes to the agency Maârif, Casablanca'],
      [
        'DELIVERY_FAILED',
        { tries: [{ ...ABSENT, reason: 'REFUSED' }] },
        en.agent.next.failed.backToSender,
      ],
      ['AT_DESTINATION_WAREHOUSE', { tries: [ABSENT] }, en.agent.next.tryAgain],
      ['AT_DESTINATION_WAREHOUSE', { addressToCorrect: true }, en.agent.next.addressToCorrect],
      [
        'AT_DESTINATION_WAREHOUSE',
        { tries: [ABSENT], goesToAgency: true },
        'Next: a van brings the parcel to the agency Maârif, Casablanca, where',
      ],
      ['AT_DESTINATION_WAREHOUSE', { deliveryMode: 'AGENCY' }, 'to the agency Maârif, Casablanca.'],
    ])('explains what happens next: %s %o', async (status, changes, text) => {
      await answerShipment(status, changes);
      await answerHistory([fakeEvent(status)]);

      expect(actions()).toContain(text);
    });
  });

  describe('cash', () => {
    const GIVE_BACK_URL = `${SHIPMENT_URL}/give-back`;
    const dialogText = () => textOf(dialog()!);
    const successText = () => textOf(page.querySelector('app-success-message')!);
    const box = () => dialog()!.querySelector<HTMLInputElement>('input[type=checkbox]')!;
    const facts = () => [...page.querySelectorAll('app-cash-facts p')].map(textOf);
    const alert = () => page.querySelector('[role=alert]')?.textContent;

    async function openGiveBack(settlement: Settlement): Promise<void> {
      await answerShipment('RETURNED', { allowedActions: ['GIVE_BACK'], settlement });
      await answerHistory([fakeEvent('RETURNED')]);
      await click(button(en.agent.giveBack.action));
    }

    async function confirmGiveBack(): Promise<TestRequest> {
      await click(box());
      await click(button(en.agent.giveBack.action, dialog()!));
      return backend.expectOne(GIVE_BACK_URL);
    }

    it('says before a cancel what the sender gets, and when', async () => {
      await open('RECEIVED_AT_AGENCY');
      await click(cancelButton());

      expect(dialogText()).toContain('To give back with the parcel: 76 MAD');
      expect(dialogText()).toContain('not now');
      expect(dialogText()).not.toContain(en.agent.cancel.homeCollection);
    });

    it('says that the home collection is not paid back', async () => {
      const price = { ...FAKE_QUOTE.price, homeCollection: 20 };
      await answerShipment('AT_ORIGIN_WAREHOUSE', {
        price,
        allowedActions: ['CANCEL'],
        cancelRefund: 36,
      });
      await answerHistory([RECEIVED]);
      await click(cancelButton());

      expect(dialogText()).toContain('To give back with the parcel: 36 MAD');
      expect(dialogText()).toContain(en.agent.cancel.homeCollection);
    });

    it('cancels a shipment without any refund', async () => {
      await answerShipment('RECEIVED_AT_AGENCY', { cancelRefund: 0 });
      await answerHistory([RECEIVED]);
      await click(cancelButton());
      expect(dialogText()).toContain(en.agent.cancel.cash.NOTHING);
      expect(dialogText()).not.toContain('MAD');

      await click(button(en.agent.cancel.action, dialog()!));
      const request = backend.expectOne(CANCEL_URL);
      expect(request.request.body).toEqual({ refund: 0 });
      request.flush(fakeShipment('CANCELED'));
      await settle();
      expect(successText()).toBe(en.agent.cancel.done.NOTHING);
    });

    it.each<[string, Settlement, string[], string]>([
      [
        'refund',
        REFUND,
        [
          'Give to \u2068Omar Client\u2069: 27 MAD',
          'I checked the ID card of Omar Client and gave back 27 MAD',
        ],
        'The parcel and 27 MAD were given back to the sender.',
      ],
      [
        'return fee',
        RETURN_FEE,
        [
          'Take from \u2068Omar Client\u2069: 35 MAD',
          'I checked the ID card of Omar Client and received 35 MAD',
          'If he does not pay, the agency keeps the parcel.',
        ],
        'The parcel was given back to the sender, who paid 35 MAD.',
      ],
    ])('gives back a parcel with a %s', async (_name, settlement, texts, done) => {
      await openGiveBack(settlement);
      for (const text of texts) {
        expect(dialogText()).toContain(text);
      }

      const request = await confirmGiveBack();
      expect(request.request.body).toEqual({ amount: settlement.amount });
      request.flush(fakeShipment('RETURNED', { settlement, givenBackAt: '2027-01-20T10:00:00Z' }));
      await settle();
      expect(successText()).toBe(done);
    });

    it('says nothing about money in the box for a refund of 0', async () => {
      await openGiveBack({ type: 'REFUND', amount: 0 });

      expect(textOf(box().closest('label')!)).toBe('I checked the ID card of Omar Client');
      expect(dialogText()).not.toContain('MAD');
      const request = await confirmGiveBack();
      expect(request.request.body).toEqual({ amount: 0 });
      request.flush(fakeShipment('RETURNED', { givenBackAt: '2027-01-20T10:00:00Z' }));
      await settle();
      expect(successText()).toBe(en.agent.giveBack.done.NOTHING);
    });

    it('on a wrong refund, loads the shipment again and waits for a new confirmation', async () => {
      await open('RECEIVED_AT_AGENCY');
      await confirmCancel();
      await fail(CANCEL_URL, 409, { expectedAmount: 56 });

      expect(dialog()).toBeNull();
      expect(alert()).toContain('it is now 56 MAD');
      await answerShipment('AT_ORIGIN_WAREHOUSE', { allowedActions: ['CANCEL'], cancelRefund: 56 });
      await answerHistory([fakeEvent('AT_ORIGIN_WAREHOUSE')]);
      backend.expectNone(CANCEL_URL);
      expect(alert()).toContain('it is now 56 MAD');

      await click(cancelButton());
      expect(alert()).toBeUndefined();
      expect(dialogText()).toContain('To give back with the parcel: 56 MAD');
      await click(button(en.agent.cancel.action, dialog()!));
      expect(backend.expectOne(CANCEL_URL).request.body).toEqual({ refund: 56 });
    });

    it('on a wrong amount to give back, says when there is nothing more to give', async () => {
      await openGiveBack(REFUND);
      const request = await confirmGiveBack();
      request.flush({ expectedAmount: 0 }, { status: 409, statusText: 'Error' });
      await settle();

      expect(dialog()).toBeNull();
      expect(alert()).toContain('it is now 0 MAD');
      await answerShipment('RETURNED', {
        allowedActions: ['GIVE_BACK'],
        settlement: { ...REFUND, amount: 0 },
      });
      await answerHistory([fakeEvent('RETURNED')]);
      backend.expectNone(GIVE_BACK_URL);
    });

    it.each<[Partial<Shipment>, string[]]>([
      [{}, []],
      [{ settlement: REFUND }, ['27 MAD to give back']],
      [{ settlement: RETURN_FEE }, ['35 MAD to pay for the return']],
      [{ settlement: REFUND, givenBackAt: '2027-01-20T10:00:00Z' }, ['27 MAD given back']],
      [
        { settlement: RETURN_FEE, givenBackAt: '2027-01-20T10:00:00Z' },
        ['35 MAD paid for the return'],
      ],
      [{ settlement: { ...REFUND, amount: 0 } }, ['Nothing to give back']],
    ])('shows the cash in the details: %o', async (changes, expected) => {
      await answerShipment('RETURNED', changes);
      await answerHistory([fakeEvent('RETURNED')]);

      expect(facts()).toEqual([en.agent.settlement.paid, ...expected]);
    });
  });

  describe('home deliveries', () => {
    const card = () => page.querySelector('app-tries-card');
    const cells = () =>
      [...card()!.querySelectorAll('tbody tr')].map((row) =>
        [...row.querySelectorAll('th, td')].map(textOf),
      );

    it('has no card without a try', async () => {
      await open('AT_DESTINATION_WAREHOUSE', [fakeEvent('AT_DESTINATION_WAREHOUSE')]);

      expect(card()).toBeNull();
    });

    it('shows each try, the newest first', async () => {
      const day = { takenAt: '2026-12-25T09:00:00Z', finishedAt: '2026-12-25T10:00:00Z' };
      const delivered = { ...ABSENT, ...day, result: 'DELIVERED', reason: null } as const;
      await answerShipment('DELIVERED', {
        tries: [ABSENT, { ...delivered, receivedBy: 'OTHER', receivedByName: 'Salma Neighbour' }],
      });
      await answerHistory([fakeEvent('DELIVERED')]);

      const [newest, oldest] = cells();
      expect(newest.slice(0, 4)).toEqual([
        en.statuses.DELIVERED,
        '–',
        'Salma Neighbour',
        'Mounir Moto',
      ]);
      expect(newest[4]).toContain('25 December 2026');
      expect(oldest.slice(0, 4)).toEqual([
        en.statuses.DELIVERY_FAILED,
        en.failureReasons.ABSENT,
        '–',
        'Mounir Moto',
      ]);
      expect(oldest[4]).toContain('24 December 2026');
    });

    it('shows a parcel taken by its recipient', async () => {
      await answerShipment('DELIVERED', {
        tries: [{ ...ABSENT, result: 'DELIVERED', reason: null, receivedBy: 'RECIPIENT' }],
      });
      await answerHistory([fakeEvent('DELIVERED')]);

      expect(cells()[0][2]).toBe(en.agent.tries.recipient);
    });

    it('shows a try that is not finished', async () => {
      await answerShipment('OUT_FOR_DELIVERY', {
        tries: [{ ...ABSENT, finishedAt: null, result: null, reason: null }],
      });
      await answerHistory([fakeEvent('OUT_FOR_DELIVERY')]);

      expect(cells()[0].slice(0, 3)).toEqual([en.statuses.OUT_FOR_DELIVERY, '–', '–']);
    });
  });

  describe('calls', () => {
    const card = () => page.querySelector('app-calls-card')!;
    const CALL = fakeCall({ note: 'Tomorrow' });

    async function openWithCalls(calls: Call[], allowed: Shipment['allowedActions']) {
      await answerShipment('READY_TO_COLLECT', { allowedActions: allowed }, calls);
      await answerHistory([fakeEvent('READY_TO_COLLECT')]);
    }

    it('shows the calls to every agent, but no form without ADD_CALL', async () => {
      await openWithCalls(
        [CALL, fakeCall({ result: 'ANSWERED', calledAt: '2026-12-26T09:00:00Z' })],
        [],
      );

      const rows = [...card().querySelectorAll('tbody tr')].map((row) => row.textContent);
      expect(rows[0]).toContain(en.agent.calls.results.ANSWERED);
      expect(rows[1]).toContain('Tomorrow');
      expect(rows[1]).toContain('Nadia Agent');
      expect(card().textContent).toContain(en.agent.calls.help);
      expect(card().querySelector('form')).toBeNull();
    });

    it('adds a call, then empties the form', async () => {
      await openWithCalls([], ['ADD_CALL']);
      expect(card().textContent).toContain(en.agent.calls.empty);
      await click(button(en.agent.calls.submit));
      expect(card().querySelector('.field__error')).not.toBeNull();
      backend.expectNone(CALLS_URL);

      await click(card().querySelector('input[value=NO_ANSWER]'));
      const note = card().querySelector<HTMLInputElement>('#call-note')!;
      note.value = ' Tomorrow ';
      note.dispatchEvent(new Event('input'));
      await click(button(en.agent.calls.submit));
      const request = backend.expectOne({ method: 'POST', url: CALLS_URL });
      expect(request.request.body).toEqual({ result: 'NO_ANSWER', note: 'Tomorrow' });
      request.flush(CALL);
      await settle();

      expect(card().querySelectorAll('tbody tr').length).toBe(1);
      expect(card().textContent).toContain(en.agent.calls.done);
      expect(card().querySelector(':checked')).toBeNull();
      expect(card().querySelector<HTMLInputElement>('#call-note')!.value).toBe('');
      expect(card().querySelector('.field__error')).toBeNull();
      expect(badge()).toBe(en.statuses.READY_TO_COLLECT);
    });

    it('refuses a note of more than 200 characters', async () => {
      await openWithCalls([], ['ADD_CALL']);
      await click(card().querySelector('input[value=ANSWERED]'));
      const note = card().querySelector<HTMLInputElement>('#call-note')!;
      note.value = 'x'.repeat(201);
      note.dispatchEvent(new Event('input'));
      await click(button(en.agent.calls.submit));

      expect(card().querySelector('.field__error')?.textContent).toContain('200');
      backend.expectNone(CALLS_URL);
    });

    it('keeps the shipment when only the calls fail', async () => {
      backend.expectOne(SHIPMENT_URL).flush(fakeShipment());
      await answerHistory([RECEIVED]);
      await fail(CALLS_URL, 503);

      expect(card().textContent).toContain(en.agent.calls.failedTitle);
      expect(badge()).toBe(en.statuses.RECEIVED_AT_AGENCY);
    });
  });

  describe('errors', () => {
    it('shows "not found" on a 404', async () => {
      await fail(SHIPMENT_URL, 404);
      backend.expectOne(HISTORY_URL);

      expect(page.querySelector('[role=alert]')?.textContent).toContain(
        en.apiErrors.notFound.title,
      );
      expect(page.querySelector('app-history-card')).toBeNull();
    });

    it('on a 503, offers to try again', async () => {
      await answerHistory([RECEIVED]);
      await fail(SHIPMENT_URL, 503);
      const alert = page.querySelector('[role=alert]')!;
      expect(alert.textContent).toContain(en.apiErrors.unavailable.title);

      await click(page.querySelector('app-error-notice button'));
      await open('RECEIVED_AT_AGENCY');
      expect(badge()).toBe(en.statuses.RECEIVED_AT_AGENCY);
    });

    it('on a 409, offers to reload the shipment', async () => {
      await open('RECEIVED_AT_AGENCY');
      await confirmCancel();
      await fail(CANCEL_URL, 409);
      expect(dialog()?.querySelector('[role=alert]')?.textContent).toContain(
        en.apiErrors.conflict.title,
      );

      await click(button(en.parcels.reload));
      await open('AT_DESTINATION_WAREHOUSE');
      expect(dialog()).toBeNull();
      expect(badge()).toBe(en.statuses.AT_DESTINATION_WAREHOUSE);
    });

    it.each([
      [403, en.agent.cancel.forbidden.text],
      [503, en.apiErrors.unavailable.title],
    ])('on a %i, explains it in the dialog', async (status, message) => {
      await open('RECEIVED_AT_AGENCY');
      await confirmCancel();
      await fail(CANCEL_URL, status);

      expect(dialog()?.querySelector('[role=alert]')?.textContent).toContain(message);
      expect(button(en.parcels.reload)).toBeNull();
      expect(badge()).toBe(en.statuses.RECEIVED_AT_AGENCY);
    });
  });

  describe('history', () => {
    it('shows the newest event first', async () => {
      await open('CANCELED', [RECEIVED, CANCELED]);

      expect(rows()).toEqual([en.statuses.CANCELED, en.statuses.RECEIVED_AT_AGENCY]);
      const headers = [...history().querySelectorAll('thead th')].map((cell) => cell.textContent);
      expect(headers).toEqual([
        en.agent.facts.status,
        en.agent.history.place,
        en.agent.history.confirmedBy,
        en.agent.history.date,
      ]);
      const cells = [...history().querySelectorAll('tbody tr:first-child td')];
      expect(cells[0].textContent?.trim()).toBe('Guéliz, Marrakech');
      expect(cells[1].textContent?.trim()).toBe('Sara Agent');
      expect(cells[2].textContent).toContain('24 December 2026');
    });

    it('shows an agency, a warehouse or the road', async () => {
      await open('IN_TRANSIT', [
        RECEIVED,
        { ...fakeEvent('AT_ORIGIN_WAREHOUSE'), placeType: 'WAREHOUSE', place: null },
        { ...fakeEvent('IN_TRANSIT'), placeType: 'ROAD', place: null, cityCode: 'CAS' },
      ]);

      const places = [...history().querySelectorAll('tbody td:nth-child(2)')];
      expect(places.map((cell) => cell.textContent?.trim())).toEqual([
        'On the road to Casablanca',
        'Marrakech warehouse',
        'Guéliz, Marrakech',
      ]);
    });

    it('shows the place and the reason of a failed home delivery', async () => {
      await open('DELIVERY_FAILED', [
        {
          ...fakeEvent('DELIVERY_FAILED'),
          placeType: 'HOME',
          place: null,
          failureReason: 'WRONG_ADDRESS',
        },
      ]);

      const cells = [...history().querySelectorAll('tbody tr > *')].map((cell) =>
        cell.textContent?.replace(/\s+/g, ' ').trim(),
      );
      expect(cells[0]).toBe(`${en.statuses.DELIVERY_FAILED} ${en.failureReasons.WRONG_ADDRESS}`);
      expect(cells[1]).toBe('At the recipient’s home, Marrakech');
    });

    it('changes its dates with the language', async () => {
      await open('RECEIVED_AT_AGENCY');
      expect(history().textContent).toContain('24 December 2026');

      TestBed.inject(LanguageService).use('fr');
      await settle();
      expect(history().textContent).toContain('24 décembre 2026');
    });

    it('shows a 404 as "no event yet"', async () => {
      await answerShipment('RECEIVED_AT_AGENCY');
      await fail(HISTORY_URL, 404);

      expect(history().textContent).toContain(en.agent.history.emptyTitle);
      expect(page.querySelector('[role=alert]')).toBeNull();
    });

    it('keeps the shipment when only tracking fails, and can try again', async () => {
      await answerShipment('RECEIVED_AT_AGENCY');
      await fail(HISTORY_URL, 503);

      expect(badge()).toBe(en.statuses.RECEIVED_AT_AGENCY);
      expect(cancelButton()).not.toBeNull();
      expect(history().querySelector('[role=alert]')?.textContent).toContain(
        en.agent.history.failedTitle,
      );

      await click(history().querySelector('button'));
      await answerHistory([RECEIVED]);
      expect(rows()).toEqual([en.statuses.RECEIVED_AT_AGENCY]);
    });

    it('stops asking when the event arrives', async () => {
      await open('RECEIVED_AT_AGENCY');
      await cancelShipment();
      backend.expectNone(HISTORY_URL);

      await wait(2000);
      await answerHistory([RECEIVED]);
      await wait(2000);
      await answerHistory([RECEIVED, CANCELED]);
      expect(rows()).toEqual([en.statuses.CANCELED, en.statuses.RECEIVED_AT_AGENCY]);

      await wait(20000);
      backend.expectNone(HISTORY_URL);
    });

    it('stops asking after 5 tries', async () => {
      await open('RECEIVED_AT_AGENCY');
      await cancelShipment();

      for (let attempt = 0; attempt < 5; attempt++) {
        await wait(2000);
        await answerHistory([RECEIVED]);
      }
      await wait(20000);
      backend.expectNone(HISTORY_URL);
    });

    it('stops asking when the page closes', async () => {
      await open('RECEIVED_AT_AGENCY');
      await cancelShipment();
      await wait(2000);
      const pending = backend.expectOne(HISTORY_URL);

      fixture.destroy();
      expect(pending.cancelled).toBe(true);
      vi.advanceTimersByTime(20000);
      backend.expectNone(HISTORY_URL);
    });

    describe('when the page opens', () => {
      const text = en.agent.history;

      it('waits on an empty history until the event arrives', async () => {
        await open('RECEIVED_AT_AGENCY', []);
        expect(history().textContent).toContain(text.waitingText);
        expect(history().querySelector('button')).toBeNull();

        await wait(2000);
        await fail(HISTORY_URL, 404);
        expect(history().textContent).toContain(text.waitingText);
        await wait(2000);
        await answerHistory([RECEIVED]);
        expect(rows()).toEqual([en.statuses.RECEIVED_AT_AGENCY]);

        await wait(20000);
        backend.expectNone(HISTORY_URL);
      });

      it('waits when the last event is not the current status', async () => {
        await open('CANCELED', [RECEIVED]);
        expect(rows()).toEqual([en.statuses.RECEIVED_AT_AGENCY]);

        await wait(2000);
        await answerHistory([RECEIVED, CANCELED]);
        expect(rows()).toEqual([en.statuses.CANCELED, en.statuses.RECEIVED_AT_AGENCY]);
      });

      it('waits too when the history answers before the shipment', async () => {
        await answerHistory([]);
        await wait(20000);
        backend.expectNone(HISTORY_URL);

        await answerShipment('RECEIVED_AT_AGENCY');
        await wait(2000);
        await answerHistory([RECEIVED]);
        expect(rows()).toEqual([en.statuses.RECEIVED_AT_AGENCY]);
      });

      it('sends no other request when the history is up to date', async () => {
        await open('CANCELED', [RECEIVED, CANCELED]);

        await wait(20000);
        backend.expectNone(HISTORY_URL);
      });

      it('offers to try again when the event never arrives', async () => {
        await open('RECEIVED_AT_AGENCY', []);
        for (let attempt = 0; attempt < 5; attempt++) {
          expect(button(text.retry, history())).toBeNull();
          await wait(2000);
          await answerHistory([]);
        }
        await wait(20000);
        backend.expectNone(HISTORY_URL);
        expect(history().textContent).toContain(text.emptyText);

        await click(button(text.retry, history()));
        await answerHistory([]);
        expect(history().textContent).toContain(text.waitingText);
        await wait(2000);
        await answerHistory([RECEIVED]);
        expect(rows()).toEqual([en.statuses.RECEIVED_AT_AGENCY]);
      });

      it('shows an error of the tracking service, and does not wait', async () => {
        await answerShipment('RECEIVED_AT_AGENCY');
        await fail(HISTORY_URL, 503);

        expect(history().querySelector('[role=alert]')?.textContent).toContain(text.failedTitle);
        await wait(20000);
        backend.expectNone(HISTORY_URL);
      });

      it('shows an error that comes while it waits', async () => {
        await open('RECEIVED_AT_AGENCY', []);
        await wait(2000);
        await fail(HISTORY_URL, 503);

        expect(history().querySelector('[role=alert]')?.textContent).toContain(text.failedTitle);
      });

      it('stops when the page closes', async () => {
        await open('RECEIVED_AT_AGENCY', []);
        await wait(2000);
        const pending = backend.expectOne(HISTORY_URL);

        fixture.destroy();
        expect(pending.cancelled).toBe(true);
        vi.advanceTimersByTime(20000);
        backend.expectNone(HISTORY_URL);
      });

      it('stops when the tracking number changes', async () => {
        await open('RECEIVED_AT_AGENCY', []);
        await wait(2000);
        const pending = backend.expectOne(HISTORY_URL);

        fixture.componentRef.setInput('trackingNumber', 'TF-OTHER');
        await settle();
        expect(pending.cancelled).toBe(true);
        backend
          .expectOne('/v1/api/shipment/agent/TF-OTHER')
          .flush({ ...fakeShipment(), trackingNumber: 'TF-OTHER' });
        backend.expectOne('/v1/api/tracking/agent/shipment-historique/TF-OTHER').flush([RECEIVED]);
        await settle();
        backend.expectOne('/v1/api/shipment/agent/TF-OTHER/calls').flush([]);

        await wait(20000);
        backend.expectNone(HISTORY_URL);
      });

      it('waits only once when the shipment is canceled at the same moment', async () => {
        await open('RECEIVED_AT_AGENCY', []);
        await wait(2000);
        const old = backend.expectOne(HISTORY_URL);

        await cancelShipment();
        expect(old.cancelled).toBe(true);

        // answerHistory fails if two requests are sent
        await wait(2000);
        await answerHistory([RECEIVED]);
        await wait(2000);
        await answerHistory([RECEIVED, CANCELED]);
        expect(rows()).toEqual([en.statuses.CANCELED, en.statuses.RECEIVED_AT_AGENCY]);

        await wait(20000);
        backend.expectNone(HISTORY_URL);
      });
    });
  });
});
