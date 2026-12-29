import { TestBed } from '@angular/core/testing';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { SessionStore } from '../../../core/auth/session-store';
import { AgencyCollections } from '../../../core/collections/collection.models';
import {
  fakeAgencyCollections,
  fakeCollection,
} from '../../../core/collections/collections.testing';
import { LANGUAGES } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { FAKE_CITIES, GUELIZ } from '../../../core/network/network.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { agentRoutes } from '../agent.routes';

const COLLECTIONS = '/v1/api/shipment/agent/collections';
const texts = TRANSLATIONS.en;
const en = texts.agent.collections;
const TO_CALL = fakeCollection('c3', {
  state: 'TO_CALL_AGAIN',
  driverName: 'Mounir Moto',
  missedVisits: 1,
});

describe('CollectionsPage of the agent', () => {
  let page: PageForTests;

  async function open(
    collections: Partial<AgencyCollections> = {},
    agencyId: string | undefined = 'agency-1',
  ): Promise<void> {
    sessionStorage.setItem('trackflow.token', fakeToken({ roles: ['AGENT'], agencyId }));
    page = await PageForTests.open('/agent/collections', [
      { path: 'agent', children: agentRoutes },
    ]);
    if (TestBed.inject(SessionStore).agencyId()) {
      await page.answer('GET', '/v1/api/network/agencies/agency-1', GUELIZ);
      await page.answer('GET', COLLECTIONS, fakeAgencyCollections(collections));
    }
    await page.answer('GET', '/v1/api/network/cities', FAKE_CITIES);
  }

  beforeEach(() => {
    // Monday 27 July 2026, 14:30 in Morocco: the morning is over.
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-07-27T13:30:00Z') });
    sessionStorage.clear();
  });

  afterEach(() => {
    page.backend.verify();
    vi.useRealTimers();
  });

  const states = () => page.cells.map(([, , , state]) => state);

  async function openPlan(): Promise<void> {
    await open({ toCallAgain: [TO_CALL] });
    await page.openTab(en.toCallAgain.tab);
    await page.click('Plan a new visit for Omar Client');
  }

  it('counts the requests of each tab, and has its place in the menu', async () => {
    await open({ planned: [fakeCollection('c1'), fakeCollection('c2')], toCallAgain: [TO_CALL] });

    expect(textOf(page.element.querySelector('h1')!)).toBe('Home collections: Guéliz, Marrakech');
    expect(page.tabs()).toEqual(['Planned (2)', 'To call again (1)', 'Finished today (0)']);
    const current = page.element.querySelector('nav [aria-current=page]');
    expect(textOf(current!)).toBe(texts.agent.menu.collections);
    await page.openTab(en.finishedToday.tab);
    expect(page.panel.textContent).toContain(en.finishedToday.empty);
  });

  it.each(LANGUAGES)('has all its texts in %s', async (language) => {
    await open({ planned: [fakeCollection('c1')], toCallAgain: [TO_CALL] });
    await page.use(language);
    await page.openTab(TRANSLATIONS[language].agent.collections.toCallAgain.tab);
    page.panel.querySelector('button')!.click();
    await page.settle();

    expect(page.dialog).not.toBeNull();
    expect(page.missingTexts).toEqual([]);
    expect(document.documentElement.dir).toBe(language === 'ar' ? 'rtl' : 'ltr');
  });

  it('explains that the account has no agency', async () => {
    await open({}, '');

    expect(page.element.textContent).toContain(texts.agent.noAgency.title);
    page.backend.expectNone(COLLECTIONS);
  });

  it('shows the sender, the address, the weight, the visit and the driver', async () => {
    await open({
      planned: [
        fakeCollection('c1'),
        fakeCollection('c2', {
          halfDay: 'AFTERNOON',
          moreThan20Kg: true,
          driverName: 'Vera Van',
        }),
      ],
    });

    const [first, second] = page.cells;
    expect(first[0]).toBe('Omar Client+212600000002');
    expect(page.panel.querySelector('th .phone')?.getAttribute('dir')).toBe('ltr');
    expect(first[1]).toBe('5 rue de la Collecte Up to 20 kg');
    expect(first[2]).toContain('28 December 2099');
    expect(first[2]).toContain('Morning, 9:00 to 13:00');
    expect(first[3]).toBe(en.states.noDriver);
    expect(second[1]).toContain(texts.collections.weights.moreThan20);
    expect(second[2]).toContain('Afternoon, 14:00 to 18:00');
    expect(second[3]).toBe('With Vera Van');
  });

  it('says how each request ended, without any action', async () => {
    const closed = (id: string, closingReason: keyof typeof en.closed) =>
      fakeCollection(id, { state: 'CLOSED', closingReason });
    await open({
      finishedToday: [
        fakeCollection('c1', { state: 'COLLECTED', trackingNumber: 'TF-1' }),
        closed('c2', 'CANCELED_BY_SENDER'),
        closed('c3', 'NOT_HOME'),
        closed('c4', 'SENDER_REFUSED'),
        closed('c5', 'ID_MISMATCH'),
      ],
    });
    await page.openTab(en.finishedToday.tab);

    expect(states()).toEqual([
      'Collected TF-1',
      en.closed.CANCELED_BY_SENDER,
      en.closed.NOT_HOME,
      en.closed.SENDER_REFUSED,
      en.closed.ID_MISMATCH,
    ]);
    expect(page.panel.querySelector('a')?.getAttribute('href')).toBe('/agent/shipments/TF-1');
    expect(page.panel.querySelectorAll('button').length).toBe(0);
  });

  it('cancels once, after a confirmation that says that nothing was paid', async () => {
    await open({ planned: [fakeCollection('c1')] });
    await page.click('Cancel the home collection of Omar Client');
    expect(page.dialog?.textContent).toContain(en.cancel.text);

    const [confirm] = page.buttons(en.cancel.action, page.dialog!);
    confirm.click();
    confirm.click();
    await page.settle();
    await page.answer('POST', `${COLLECTIONS}/c1/cancel`, fakeCollection('c1'));
    await page.answer('GET', COLLECTIONS, fakeAgencyCollections());

    expect(page.dialog).toBeNull();
    expect(page.success).toBe('The home collection of Omar Client is canceled.');
  });

  it('keeps the request when the agent goes back', async () => {
    await open({ planned: [fakeCollection('c1')] });
    await page.click('Cancel the home collection of Omar Client');
    await page.click(en.cancel.back, page.dialog!);

    expect(page.dialog).toBeNull();
  });

  it('reloads the list when the request was finished by someone else', async () => {
    await open({ planned: [fakeCollection('c1')] });
    await page.click('Cancel the home collection of Omar Client');
    await page.click(en.cancel.action, page.dialog!);
    await page.fail('POST', `${COLLECTIONS}/c1/cancel`, 409);
    expect(page.alert).toContain(en.changed.title);

    await page.click(texts.parcels.reload, page.dialog!);
    await page.answer('GET', COLLECTIONS, fakeAgencyCollections());
    expect(page.dialog).toBeNull();
    expect(page.panel.textContent).toContain(en.planned.empty);
  });

  it('plans the last visit, without the half-day that is over', async () => {
    await openPlan();
    expect(states()).toEqual([en.states.callSender]);
    expect(page.dialog?.textContent).toContain(en.plan.last);
    expect(page.dialog?.querySelector('dd [dir=ltr]')?.textContent).toBe('+212600000002');

    await page.click(en.plan.save, page.dialog!);
    expect(page.dialog?.textContent).toContain(texts.validation.required);
    expect(document.activeElement?.id).toBe('visit-day');

    await page.fill({ 'visit-day': '2026-07-27' });
    expect(page.element.querySelector('input[value=MORNING]')).toBeNull();
    await page.choose('AFTERNOON');
    await page.click(en.plan.save, page.dialog!);
    const { request } = await page.answer('PUT', `${COLLECTIONS}/c3/visit`, TO_CALL);
    expect(request.body).toEqual({ visitDay: '2026-07-27', halfDay: 'AFTERNOON' });
    await page.answer('GET', COLLECTIONS, fakeAgencyCollections());

    expect(page.success).toBe('The last visit for Omar Client is planned.');
  });

  it('explains a refused day, and no longer offers it', async () => {
    await openPlan();
    await page.fill({ 'visit-day': '2026-07-27' });
    await page.choose('AFTERNOON');
    vi.setSystemTime(new Date('2026-07-27T17:00:00Z'));
    await page.click(en.plan.save, page.dialog!);
    await page.fail('PUT', `${COLLECTIONS}/c3/visit`, 400);

    expect(page.alert).toContain(en.visitRefused.title);
    expect(page.options('visit-day')[1]).toContain('28 July');
  });
});
