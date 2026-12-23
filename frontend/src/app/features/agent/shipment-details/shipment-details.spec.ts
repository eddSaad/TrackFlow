import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LanguageService } from '../../../core/i18n/language.service';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { ShipmentStatus, TrackingEvent } from '../../../core/shipments/shipment.models';
import { FAKE_NUMBER, fakeEvent, fakeShipment } from '../../../core/shipments/shipment.testing';
import { ShipmentDetails } from './shipment-details';

const SHIPMENT_URL = `/v1/api/shipment/agent/${FAKE_NUMBER}`;
const UPDATE_URL = '/v1/api/shipment/agent/updateStatus';
const HISTORY_URL = `/v1/api/tracking/agent/shipment-historique/${FAKE_NUMBER}`;
const en = TRANSLATIONS.en;
const CREATED = fakeEvent('CREATED');
const PICKED_UP = fakeEvent('PICKED_UP', 'CREATED');

describe('ShipmentDetails', () => {
  let fixture: ComponentFixture<ShipmentDetails>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(async () => {
    // Only the polling uses setInterval: Angular keeps its real timers.
    vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] });
    localStorage.clear();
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
  });

  afterEach(() => {
    backend.verify();
    vi.useRealTimers();
  });

  async function settle(): Promise<void> {
    await new Promise((resolve) => setTimeout(resolve));
    fixture.detectChanges();
  }

  async function answerShipment(status: ShipmentStatus): Promise<void> {
    backend.expectOne(SHIPMENT_URL).flush(fakeShipment(status));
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

  async function open(status: ShipmentStatus, events = [CREATED]): Promise<void> {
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

  const choices = () => [...page.querySelectorAll('.choice')];
  const labels = () => choices().map((choice) => choice.querySelector('strong')?.textContent);
  const confirmButton = () => page.querySelector<HTMLButtonElement>('.confirm')!;
  const badge = () => page.querySelector('app-status-badge')?.textContent?.trim();
  const history = () => page.querySelector('app-history-card')!;
  const rows = () =>
    [...history().querySelectorAll('tbody th')].map((cell) => cell.textContent?.trim());

  async function saveNextStatus(): Promise<void> {
    await click(choices()[0]);
    await click(confirmButton());
    backend.expectOne(UPDATE_URL).flush(fakeShipment('PICKED_UP'));
    await settle();
  }

  describe('status', () => {
    it.each([
      ['CREATED', ['PICKED_UP', 'CANCELED']],
      ['PICKED_UP', ['IN_TRANSIT', 'FAILED']],
      ['IN_TRANSIT', ['OUT_FOR_DELIVERY', 'FAILED']],
      ['OUT_FOR_DELIVERY', ['DELIVERED', 'FAILED']],
      ['FAILED', ['OUT_FOR_DELIVERY', 'RETURNED']],
    ] as [ShipmentStatus, ShipmentStatus[]][])('%s offers only %s', async (status, next) => {
      await open(status);

      expect(labels()).toEqual(next.map((name) => en.statuses[name]));
    });

    it.each(['DELIVERED', 'CANCELED', 'RETURNED'] as const)('%s is final', async (status) => {
      await open(status);

      expect(choices()).toHaveLength(0);
      expect(confirmButton()).toBeNull();
      expect(page.textContent).toContain(en.agent.details.final);
    });

    it('sends nothing before the agent confirms, then shows the status of the answer', async () => {
      await open('CREATED');
      expect(confirmButton().disabled).toBe(true);

      await click(choices()[0]);
      backend.expectNone(UPDATE_URL);
      expect(confirmButton().textContent).toContain(en.statuses.PICKED_UP);

      await click(confirmButton());
      confirmButton().click();
      const { request } = backend.expectOne(UPDATE_URL);
      expect(request.method).toBe('PATCH');
      expect(request.body).toEqual({ trackingNumber: FAKE_NUMBER, status: 'PICKED_UP' });
    });

    it('uses the answer of the PATCH, without loading the shipment again', async () => {
      await open('CREATED');
      await saveNextStatus();

      backend.expectNone(SHIPMENT_URL);
      expect(badge()).toBe(en.statuses.PICKED_UP);
      const message = page.querySelector('app-status-update [role=status]')?.textContent;
      expect(message).toContain(en.agent.details.savedTitle);
      expect(message).toContain(en.agent.details.savedText);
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
      await answerHistory([CREATED]);
      await fail(SHIPMENT_URL, 503);
      const alert = page.querySelector('[role=alert]')!;
      expect(alert.textContent).toContain(en.apiErrors.unavailable.title);

      await click(page.querySelector('app-error-notice button'));
      await open('CREATED');
      expect(badge()).toBe(en.statuses.CREATED);
    });

    it('on a 409, offers to reload the shipment', async () => {
      await open('CREATED');
      await click(choices()[0]);
      await click(confirmButton());
      await fail(UPDATE_URL, 409);
      expect(page.querySelector('[role=alert]')?.textContent).toContain(
        en.apiErrors.conflict.title,
      );

      await click(page.querySelector('app-error-notice button'));
      await open('CANCELED');
      expect(badge()).toBe(en.statuses.CANCELED);
      expect(page.querySelector('[role=alert]')).toBeNull();
    });

    it('on a 503 while saving, keeps the choice', async () => {
      await open('CREATED');
      await click(choices()[0]);
      await click(confirmButton());
      await fail(UPDATE_URL, 503);

      expect(page.querySelector('[role=alert]')?.textContent).toContain(
        en.apiErrors.unavailable.title,
      );
      expect(badge()).toBe(en.statuses.CREATED);
      expect(confirmButton().disabled).toBe(false);
    });
  });

  describe('history', () => {
    it('shows the newest event first', async () => {
      await open('PICKED_UP', [CREATED, PICKED_UP]);

      expect(rows()).toEqual([en.statuses.PICKED_UP, en.statuses.CREATED]);
      expect(history().textContent).toContain(en.agent.history.first);
    });

    it('changes its dates with the language', async () => {
      await open('CREATED');
      expect(history().textContent).toContain('22 December 2026');

      TestBed.inject(LanguageService).use('fr');
      await settle();
      expect(history().textContent).toContain('22 décembre 2026');
    });

    it('shows a 404 as "no event yet"', async () => {
      await answerShipment('CREATED');
      await fail(HISTORY_URL, 404);

      expect(history().textContent).toContain(en.agent.history.emptyTitle);
      expect(page.querySelector('[role=alert]')).toBeNull();
    });

    it('keeps the shipment when only tracking fails, and can try again', async () => {
      await answerShipment('CREATED');
      await fail(HISTORY_URL, 503);

      expect(badge()).toBe(en.statuses.CREATED);
      expect(choices()).toHaveLength(2);
      expect(history().querySelector('[role=alert]')?.textContent).toContain(
        en.agent.history.failedTitle,
      );

      await click(history().querySelector('button'));
      await answerHistory([CREATED]);
      expect(rows()).toEqual([en.statuses.CREATED]);
    });

    it('stops asking when the event arrives', async () => {
      await open('CREATED');
      await saveNextStatus();
      backend.expectNone(HISTORY_URL);

      await wait(2000);
      await answerHistory([CREATED]);
      await wait(2000);
      await answerHistory([CREATED, PICKED_UP]);
      expect(rows()).toEqual([en.statuses.PICKED_UP, en.statuses.CREATED]);

      await wait(20000);
      backend.expectNone(HISTORY_URL);
    });

    it('stops asking after 5 tries', async () => {
      await open('CREATED');
      await saveNextStatus();

      for (let attempt = 0; attempt < 5; attempt++) {
        await wait(2000);
        await answerHistory([CREATED]);
      }
      await wait(20000);
      backend.expectNone(HISTORY_URL);
    });

    it('stops asking when the page closes', async () => {
      await open('CREATED');
      await saveNextStatus();
      await wait(2000);
      const pending = backend.expectOne(HISTORY_URL);

      fixture.destroy();
      expect(pending.cancelled).toBe(true);
      vi.advanceTimersByTime(20000);
      backend.expectNone(HISTORY_URL);
    });
  });
});
