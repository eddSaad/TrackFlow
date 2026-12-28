import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { fakeToken } from '../../../core/auth/fake-token.testing';
import { SessionStore } from '../../../core/auth/session-store';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { PageForTests } from '../../../shared/testing/page.testing';
import { CustomerLayout } from './customer-layout';

const en = TRANSLATIONS.en;

describe('CustomerLayout', () => {
  it('shows the name, the current page and the language, and logs out', async () => {
    sessionStorage.setItem(
      'trackflow.token',
      fakeToken({ roles: ['CUSTOMER'], name: 'Sara Client' }),
    );
    const page = await PageForTests.open('/customer/shipments/TF-1', [
      { path: 'customer', component: CustomerLayout, children: [{ path: '**', children: [] }] },
      { path: 'login', children: [] },
    ]);

    expect(page.element.querySelector('.bar__name')?.textContent?.trim()).toBe('Sara Client');
    expect(page.element.querySelector('app-language-switcher')).not.toBeNull();
    const link = page.element.querySelector('nav a')!;
    expect(link.textContent?.trim()).toBe(en.customer.menu.shipments);
    expect(link.getAttribute('aria-current')).toBe('page');

    await page.click(en.workspace.logout);
    expect(TestBed.inject(SessionStore).isActive()).toBe(false);
    expect(TestBed.inject(Router).url).toBe('/login');
  });
});
