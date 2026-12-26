import { TestBed } from '@angular/core/testing';
import { SessionStore } from '../../../core/auth/session-store';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES, GUELIZ } from '../../../core/network/network.testing';
import { REFUND, RETURN_FEE } from '../../../core/shipments/shipment.testing';
import { networkDay } from '../../../core/time/network-time';
import { Desk } from '../../../core/transports/desk.models';
import { fakeDesk, fakeDeskParcel } from '../../../core/transports/transport.testing';
import { PageForTests } from '../../../shared/testing/page.testing';
import { DeskPage } from './desk';

const DESK = '/v1/api/shipment/agent/desk';
const { agent, parcels: parcelTexts } = TRANSLATIONS.en;
const en = agent.desk;
const ROUND = { id: 'round-1', time: '12:00', driverName: 'Vera Van' };
const LATER_ROUND = { id: 'round-2', time: '15:30', driverName: 'Walid Van' };
const SENDER = 'Omar Client+212600000002';

describe('DeskPage', () => {
  let page: PageForTests;

  async function open(desk: Partial<Desk>, token = fakeToken({ agencyId: 'agency-1' })) {
    sessionStorage.clear();
    page = await PageForTests.open('/agent/desk', [
      { path: 'agent/desk', component: DeskPage },
      { path: 'agent/shipments/:trackingNumber', children: [] },
    ]);
    TestBed.inject(SessionStore).start(token);
    await page.settle();
    if (TestBed.inject(SessionStore).agencyId()) {
      await page.answer('GET', '/v1/api/network/agencies/agency-1', GUELIZ);
      await page.answer('GET', DESK, fakeDesk(desk));
    }
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
  }

  afterEach(() => page.backend.verify());

  function inDays(days: number): string {
    return networkDay(new Date(Date.now() + days * 24 * 60 * 60 * 1000));
  }

  it('has the name of the agency, and the number of parcels of each tab', async () => {
    await open({ toSend: [fakeDeskParcel('TF-1'), fakeDeskParcel('TF-2')] });

    expect(page.element.querySelector('h1')?.textContent).toContain('My agency: Guéliz, Marrakech');
    expect(page.tabs()).toEqual([
      'To send (2)',
      'Arriving (0)',
      'Ready to collect (0)',
      'To give back (0)',
    ]);
    await page.openTab(en.arriving.tab);
    expect(page.panel.textContent).toContain(en.arriving.empty);
    await page.openTab(en.ready.tab);
    expect(page.panel.textContent).toContain(en.ready.empty);
    await page.openTab(en.giveBack.tab);
    expect(page.panel.textContent).toContain(en.giveBack.empty);
  });

  it('explains that the account has no agency', async () => {
    await open({}, fakeToken());

    expect(page.element.textContent).toContain(agent.noAgency.title);
    page.backend.expectNone(DESK);
  });

  it('keeps the lists when a reload fails', async () => {
    await open({ toSend: [fakeDeskParcel('TF-1')], rounds: [ROUND] });
    await page.click(parcelTexts.reload);
    await page.fail('GET', DESK, 503);

    expect(page.alert).toContain(TRANSLATIONS.en.apiErrors.unavailable.title);
    expect(page.cells.length).toBe(1);
    await page.click(parcelTexts.retry);
    await page.answer('GET', DESK, fakeDesk());
    expect(page.panel.textContent).toContain(en.toSend.empty);
  });

  describe('to send', () => {
    const PARCELS = [
      fakeDeskParcel('TF-1'),
      fakeDeskParcel('TF-2', { deliveryMode: 'HOME', weightKg: 1.5 }),
    ];

    it('shows the parcels, with a link to each shipment', async () => {
      await open({ toSend: PARCELS, rounds: [ROUND] });

      expect(page.cells[1]).toEqual([
        'TF-2',
        SENDER,
        'Maârif, Casablanca',
        '1.5 kg',
        TRANSLATIONS.en.deliveryModes.HOME.label,
      ]);
      expect(page.panel.querySelector('tbody a')?.getAttribute('href')).toBe(
        '/agent/shipments/TF-1',
      );
    });

    it('gives the ticked parcels to the only round, then reloads', async () => {
      await open({ toSend: PARCELS, rounds: [ROUND] });
      expect(page.value('round')).toBe('round-1');

      await page.click(en.toSend.giveNone);
      expect(page.alert).toBe(en.toSend.tickOne);

      await page.tick('Tick TF-1');
      expect(page.buttons('Give 1 parcel').length).toBe(1);
      await page.tick('Tick TF-2');
      await page.click('Give 2 parcels');
      const request = await page.answer('POST', `${DESK}/give`, null);
      expect(request.request.body).toEqual({
        roundId: 'round-1',
        trackingNumbers: ['TF-1', 'TF-2'],
      });

      expect(page.success).toBe('You gave 2 parcels to Vera Van.');
      expect(document.activeElement?.textContent).toContain('You gave 2 parcels');
      expect(page.box('Tick TF-1').checked).toBe(false);
      await page.answer('GET', DESK, fakeDesk({ rounds: [ROUND] }));
      expect(page.tabs()[0]).toBe('To send (0)');
      expect(page.success).toBe('You gave 2 parcels to Vera Van.');
    });

    it('asks which round when there are several', async () => {
      await open({ toSend: PARCELS, rounds: [ROUND, LATER_ROUND] });
      await page.tick(parcelTexts.tickAll);
      await page.click('Give 2 parcels');
      page.backend.expectNone(`${DESK}/give`);
      expect(document.activeElement?.id).toBe('round');

      await page.fill({ round: 'round-2' });
      await page.click('Give 2 parcels');
      const request = await page.answer('POST', `${DESK}/give`, null);
      expect(request.request.body).toMatchObject({ roundId: 'round-2' });
      await page.answer('GET', DESK, fakeDesk());
    });

    it('has no button and no box when no round is on the road', async () => {
      await open({ toSend: PARCELS });

      expect(page.panel.textContent).toContain(en.toSend.noRound.title);
      expect(page.panel.querySelector('button, input')).toBeNull();
      expect(page.cells.length).toBe(2);
    });

    it('names the refused parcels and offers to reload', async () => {
      await open({ toSend: PARCELS, rounds: [ROUND] });
      await page.tick(parcelTexts.tickAll);
      await page.click('Give 2 parcels');
      await page.fail('POST', `${DESK}/give`, 409, { trackingNumbers: ['TF-2'] });

      expect(page.alert).toContain(parcelTexts.refused.title);
      expect(page.alert).toContain('Nothing was saved');
      expect(page.alert).toContain('TF-2');
      expect(page.alert).not.toContain('TF-1');
      expect(page.success).toBe('');
      expect(page.box('Tick TF-1').checked).toBe(true);

      await page.click(parcelTexts.reload, page.panel);
      await page.answer('GET', DESK, fakeDesk({ toSend: [PARCELS[0]], rounds: [ROUND] }));
      expect(page.alert).toBeUndefined();
      expect(page.buttons('Give 1 parcel').length).toBe(1);
    });

    it('explains that the round is back when there is no refused parcel', async () => {
      await open({ toSend: PARCELS, rounds: [ROUND] });
      await page.tick('Tick TF-1');
      await page.click('Give 1 parcel');
      await page.fail('POST', `${DESK}/give`, 409);

      expect(page.alert).toContain(en.toSend.roundBack.title);
    });
  });

  describe('arriving', () => {
    const ARRIVING = [
      { ...fakeDeskParcel('TF-1'), missing: false },
      { ...fakeDeskParcel('TF-2', { reason: 'RETURN' }), missing: true },
      { ...fakeDeskParcel('TF-3', { reason: 'CANCELED' }), missing: false },
    ];

    it('shows the reason and the state of each parcel', async () => {
      await open({ arriving: ARRIVING });
      await page.openTab(en.arriving.tab);

      expect(page.cells).toEqual([
        ['TF-1', SENDER, en.arriving.forCollection, parcelTexts.withDriver],
        ['TF-2', SENDER, parcelTexts.reasons.RETURN, parcelTexts.missing],
        ['TF-3', SENDER, parcelTexts.reasons.CANCELED, parcelTexts.withDriver],
      ]);
    });

    it('receives the ticked parcels', async () => {
      await open({ arriving: ARRIVING });
      await page.openTab(en.arriving.tab);
      await page.click(en.arriving.receiveNone);
      expect(page.alert).toBe(en.arriving.tickOne);

      await page.tick('Tick TF-1', 'Tick TF-2');
      await page.click('Receive 2 parcels');
      const request = await page.answer('POST', `${DESK}/receive`, null);
      expect(request.request.body).toEqual({ trackingNumbers: ['TF-1', 'TF-2'] });
      await page.answer('GET', DESK, fakeDesk({ arriving: [ARRIVING[2]] }));

      expect(page.success).toBe('You received 2 parcels.');
      expect(page.cells.length).toBe(1);
      expect(page.box('Tick TF-3').checked).toBe(false);
    });

    it('names the refused parcels', async () => {
      await open({ arriving: ARRIVING });
      await page.openTab(en.arriving.tab);
      await page.tick('Tick TF-1');
      await page.click('Receive 1 parcel');
      await page.fail('POST', `${DESK}/receive`, 409, { trackingNumbers: ['TF-1'] });

      expect(page.alert).toContain('TF-1');
      expect(page.alert).toContain(parcelTexts.refused.title);
    });
  });

  it('shows the time left to collect, and highlights the last days', async () => {
    const ready = [10, 3, 0, -1].map((days, index) => ({
      ...fakeDeskParcel(`TF-${index}`),
      lastDayToCollect: inDays(days),
      calls: index,
    }));
    await open({ ready });
    await page.openTab(en.ready.tab);

    const [far, few, today, over] = page.cells;
    expect(far[2]).toMatch(/^10 days left Last day: /);
    expect(far[3]).toBe('0 calls');
    expect(few[2]).toMatch(/^3 days left/);
    expect(few[3]).toBe('1 call');
    expect(today[2]).toContain(en.ready.today);
    expect(over[2]).toContain(en.ready.over);
    const badges = [...page.panel.querySelectorAll('tbody tr')].map(
      (row) => row.querySelectorAll('app-badge').length,
    );
    expect(badges).toEqual([0, 1, 1, 1]);
  });

  it('shows why a parcel goes back to its sender, and what the agent takes or gives', async () => {
    await open({
      giveBack: [
        { ...fakeDeskParcel('TF-1', { reason: 'RETURN' }), settlement: RETURN_FEE },
        { ...fakeDeskParcel('TF-2', { reason: 'CANCELED' }), settlement: REFUND },
        {
          ...fakeDeskParcel('TF-3', { reason: 'CANCELED' }),
          settlement: { ...REFUND, amount: 0 },
        },
      ],
    });
    await page.openTab(en.giveBack.tab);

    expect(page.panel.textContent).toContain(en.giveBack.help);
    expect(page.cells).toEqual([
      ['TF-1', SENDER, parcelTexts.reasons.RETURN, 'Take 35 MAD'],
      ['TF-2', SENDER, parcelTexts.reasons.CANCELED, 'Give back 27 MAD'],
      ['TF-3', SENDER, parcelTexts.reasons.CANCELED, 'Nothing to give back'],
    ]);
    const tones = [...page.panel.querySelectorAll('app-settlement-badge app-badge')].map(
      ({ className }) => className,
    );
    expect(new Set(tones).size).toBe(3);
  });

  it('moves between the tabs with the arrow keys', async () => {
    await open({});
    const tabs = [...page.element.querySelectorAll<HTMLElement>('[role=tab]')];
    tabs[0].focus();
    tabs[0].dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowLeft', bubbles: true }));
    await page.settle();

    expect(document.activeElement).toBe(tabs[3]);
    expect(tabs[3].getAttribute('aria-selected')).toBe('true');
    expect(tabs[0].tabIndex).toBe(-1);
  });
});
