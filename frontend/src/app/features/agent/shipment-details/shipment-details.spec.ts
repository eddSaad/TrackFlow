import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LanguageService } from '../../../core/i18n/language.service';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES } from '../../../core/network/network.testing';
import { Shipment, ShipmentStatus, TrackingEvent } from '../../../core/shipments/shipment.models';
import { FAKE_NUMBER, fakeEvent, fakeShipment } from '../../../core/shipments/shipment.testing';
import { installDialogForTests } from '../../../shared/ui/dialog/dialog.testing';
import { ShipmentDetails } from './shipment-details';

const SHIPMENT_URL = `/v1/api/shipment/agent/${FAKE_NUMBER}`;
const CANCEL_URL = `${SHIPMENT_URL}/cancel`;
const CITIES_URL = '/v1/api/network/cities';
const HISTORY_URL = `/v1/api/tracking/agent/shipment-historique/${FAKE_NUMBER}`;
const en = TRANSLATIONS.en;
const RECEIVED = fakeEvent('RECEIVED_AT_AGENCY');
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
  ): Promise<void> {
    backend.expectOne(SHIPMENT_URL).flush(fakeShipment(status, changes));
    await settle();
  }

  async function answerHistory(events: TrackingEvent[]): Promise<void> {
    backend.expectOne(HISTORY_URL).flush(events);
    await settle();
  }

  async function fail(url: string, status: number): Promise<void> {
    backend.expectOne(url).flush({ message: 'backend text' }, { status, statusText: 'Error' });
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
    it.each(['DELIVERED', 'CANCELED', 'RETURNED'] as const)('%s is final', async (status) => {
      await open(status);

      expect(actions()).toContain(en.agent.details.final);
      expect(cancelButton()).toBeNull();
    });

    it.each(['RECEIVED_AT_AGENCY', 'AT_ORIGIN_WAREHOUSE', 'READY_TO_COLLECT'] as const)(
      '%s without an allowed action offers nothing',
      async (status) => {
        await answerShipment(status, { allowedActions: [] });
        await answerHistory([RECEIVED]);

        expect(actions()).toContain(en.agent.details.nothingToDo);
        expect(cancelButton()).toBeNull();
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
      expect(dialog()?.textContent).toContain(en.agent.cancel.text);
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
      request.flush(fakeShipment('CANCELED'));
      await settle();

      backend.expectNone(SHIPMENT_URL);
      expect(dialog()).toBeNull();
      expect(badge()).toBe(en.statuses.CANCELED);
      expect(actions()).toContain(en.agent.details.final);
      expect(page.querySelector('app-success-message')?.textContent).toContain(
        en.agent.cancel.done,
      );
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

      await click(button(en.agent.details.reload));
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
      expect(button(en.agent.details.reload)).toBeNull();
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
        backend.expectOne('/v1/api/shipment/agent/TF-OTHER').flush(fakeShipment());
        backend.expectOne('/v1/api/tracking/agent/shipment-historique/TF-OTHER').flush([RECEIVED]);
        await settle();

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
