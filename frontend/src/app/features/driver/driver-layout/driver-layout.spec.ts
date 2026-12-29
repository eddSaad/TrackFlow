import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { SessionStore } from '../../../core/auth/session-store';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { openDriverPage } from '../driver-page.testing';

const en = TRANSLATIONS.en;
const { menu } = en.driver;

describe('DriverLayout', () => {
  const links = (page: PageForTests) => [...page.element.querySelectorAll('nav a')];

  it('shows the name and the type of the driver', async () => {
    const page = await openDriverPage('/driver', 'MOTORBIKE');

    expect(textOf(page.element.querySelector('.bar__driver')!)).toBe('Mounir Motorbike Motorbike');
    expect(page.element.querySelector('app-language-switcher')).not.toBeNull();
  });

  it.each([
    ['MOTORBIKE', '/driver/deliveries/TF-1', [menu.deliveries, menu.collections], menu.deliveries],
    [
      'VAN',
      '/driver/collections/c1',
      [menu.round, menu.deliveries, menu.collections],
      menu.collections,
    ],
    ['INTERCITY', '/driver', [], undefined],
  ] as const)('gives its links to a %s driver', async (type, url, expected, current) => {
    const page = await openDriverPage(url, type);

    expect(links(page).map(textOf)).toEqual(expected);
    const marked = links(page).filter((link) => link.getAttribute('aria-current') === 'page');
    expect(marked.map(textOf)).toEqual(current ? [current] : []);
  });

  it.each(['/driver/collections', '/driver/collections/c1'])(
    'closes %s for an intercity driver',
    async (url) => {
      await openDriverPage(url, 'INTERCITY');

      expect(TestBed.inject(Router).url).toBe('/driver/trip');
    },
  );

  it('asks a driver without a type to log in again', async () => {
    const page = await openDriverPage('/driver');
    expect(page.element.textContent).toContain(en.driver.noType.text);

    TestBed.inject(SessionStore);
    page.buttons(en.driver.noType.action)[0].click();
    expect(TestBed.inject(SessionStore).isActive()).toBe(false);
  });
});
