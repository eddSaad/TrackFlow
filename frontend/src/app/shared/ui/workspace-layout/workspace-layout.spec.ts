import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { FAKE_EMAIL, fakeToken } from '../../../core/auth/fake-token.testing';
import { SessionStore } from '../../../core/auth/session-store';
import { TRANSLATIONS, translationsForTests } from '../../../core/i18n/translations.testing';
import { AdminLayout } from '../../../features/admin/admin-layout/admin-layout';
import { DispatcherLayout } from '../../../features/dispatcher/dispatcher-layout/dispatcher-layout';
import { AgentLayout } from '../../../features/agent/agent-layout/agent-layout';

const en = TRANSLATIONS.en;

describe('WorkspaceLayout', () => {
  async function open(url: string, name?: string): Promise<HTMLElement> {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [translationsForTests()],
      providers: [
        provideRouter([
          { path: 'agent', component: AgentLayout, children: [{ path: '**', children: [] }] },
          { path: 'admin', component: AdminLayout, children: [{ path: '**', children: [] }] },
          {
            path: 'dispatcher',
            component: DispatcherLayout,
            children: [{ path: '**', children: [] }],
          },
          { path: 'login', children: [] },
        ]),
      ],
    });
    TestBed.inject(SessionStore).start(fakeToken({ name }));
    const harness = await RouterTestingHarness.create(url);
    await harness.fixture.whenStable();
    return harness.fixture.nativeElement as HTMLElement;
  }

  const current = (page: HTMLElement) =>
    [...page.querySelectorAll('nav [aria-current=page]')].map((link) => link.textContent?.trim());

  it.each([
    ['/agent/shipments/new', en.agent.menu.newShipment],
    ['/agent/shipments', en.agent.menu.findShipment],
    ['/agent/shipments/TF-1', en.agent.menu.findShipment],
    ['/agent/desk', en.agent.menu.desk],
    ['/agent/cash?date=2026-12-26', en.agent.menu.cash],
    ['/dispatcher/rounds', en.dispatcher.menu.rounds],
    ['/dispatcher/arrivals', en.dispatcher.menu.arrivals],
    ['/dispatcher/trips', en.dispatcher.menu.trips],
    ['/admin/statistics?days=30', en.admin.menu.statistics],
    ['/admin/agencies', en.admin.menu.agencies],
    ['/admin/staff?role=AGENT', en.admin.menu.staff],
  ])('on %s, marks "%s" as the current page', async (url, label) => {
    expect(current(await open(url))).toEqual([label]);
  });

  it('shows the name and the role', async () => {
    const page = await open('/agent/shipments', 'سارة العلمي');

    expect(page.querySelector('.user__name')?.textContent?.trim()).toBe('سارة العلمي');
    expect(page.querySelector('.user__role')?.textContent).toBe(en.roles.AGENT);
    expect(page.textContent).not.toContain(FAKE_EMAIL);
  });

  it('shows the email when the token has no name', async () => {
    const name = (await open('/agent/shipments')).querySelector('.user__name');

    expect(name?.textContent?.trim()).toBe(FAKE_EMAIL);
    expect(name?.getAttribute('dir')).toBe('ltr');
  });

  it('logs out', async () => {
    const page = await open('/admin/agencies');

    page.querySelector<HTMLButtonElement>('button.menu__item')!.click();
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/login'));

    expect(TestBed.inject(SessionStore).isActive()).toBe(false);
  });
});
