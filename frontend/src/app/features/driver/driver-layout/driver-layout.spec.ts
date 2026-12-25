import { TestBed } from '@angular/core/testing';
import { SessionStore } from '../../../core/auth/session-store';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { PageForTests, textOf } from '../../../shared/testing/page.testing';
import { openDriverPage } from '../driver-page.testing';

const en = TRANSLATIONS.en;

describe('DriverLayout', () => {
  const links = (page: PageForTests) => [...page.element.querySelectorAll('nav a')];

  it.each([
    ['MOTORBIKE', 'Motorbike'],
    ['INTERCITY', 'Intercity'],
  ] as const)('shows the name and the type of a %s driver, without links', async (type, label) => {
    const page = await openDriverPage('/driver', type);

    expect(textOf(page.element.querySelector('.bar__driver')!)).toBe(`Mounir Motorbike ${label}`);
    expect(page.element.querySelector('app-language-switcher')).not.toBeNull();
    expect(links(page)).toEqual([]);
  });

  it('gives two links to a van driver, also on the page of a parcel', async () => {
    const page = await openDriverPage('/driver/deliveries/TF-1', 'VAN');

    expect(links(page).map(textOf)).toEqual([en.driver.menu.round, en.driver.menu.deliveries]);
    expect(links(page).map((link) => link.getAttribute('aria-current'))).toEqual([null, 'page']);
  });

  it('asks a driver without a type to log in again', async () => {
    const page = await openDriverPage('/driver');
    expect(page.element.textContent).toContain(en.driver.noType.text);

    TestBed.inject(SessionStore);
    page.buttons(en.driver.noType.action)[0].click();
    expect(TestBed.inject(SessionStore).isActive()).toBe(false);
  });
});
