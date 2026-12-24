import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { LanguageService } from '../../../core/i18n/language.service';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import {
  CLOSED_AGENCY,
  FAKE_CITIES,
  FAKE_REGIONS,
  GUELIZ,
  MAARIF,
} from '../../../core/network/network.testing';
import { PageForTests } from '../../../shared/testing/page.testing';
import { openAdminPage } from '../admin-page.testing';

const REGIONS = '/v1/api/network/regions';
const CITIES = '/v1/api/network/cities';
const AGENCIES = '/v1/api/network/admin/agencies';
const STAFF = '/v1/api/staff';
const en = TRANSLATIONS.en.admin;
const NAME = 'Guéliz, Marrakech';

describe('AgenciesPage', () => {
  let page: PageForTests;

  beforeEach(async () => {
    page = await openAdminPage('/admin/agencies');
  });

  afterEach(() => page.backend.verify());

  async function load(agencies = [GUELIZ, MAARIF, CLOSED_AGENCY]): Promise<void> {
    await page.answer('GET', REGIONS, FAKE_REGIONS);
    await page.answer('GET', CITIES, FAKE_CITIES);
    await page.answer('GET', AGENCIES, agencies);
  }

  describe('list', () => {
    it('shows the agencies, their city, their state and their number', async () => {
      expect(page.element.textContent).toContain(en.list.loading);
      await load();

      expect(page.names).toEqual(['Guéliz', 'Maârif', 'Daoudiate']);
      expect(page.rows[0].textContent).toContain('Marrakech');
      expect(page.rows[0].textContent).toContain(en.states.ACTIVE);
      expect(page.rows[2].textContent).toContain(en.states.DEACTIVATED);
      expect(page.element.textContent).toContain(en.agencies.count.replace('{{count}}', '3'));
    });

    it('shows the Arabic names in Arabic', async () => {
      await load();

      TestBed.inject(LanguageService).use('ar');
      await page.settle();

      expect(page.rows[0].textContent).toContain('مراكش');
      expect(page.options('city-filter')).toContain('آسفي');
    });

    it('filters by city and by state, without sending the empty filters', async () => {
      await page.answer('GET', REGIONS, FAKE_REGIONS);
      await page.answer('GET', CITIES, FAKE_CITIES);
      const first = await page.answer('GET', AGENCIES, [GUELIZ, MAARIF, CLOSED_AGENCY]);
      expect(first.request.params.keys()).toEqual([]);

      await page.fill({ 'city-filter': 'MAR' });
      await page.answer('GET', AGENCIES, [GUELIZ, CLOSED_AGENCY]);
      await page.click(en.list.deactivated);

      const { request } = await page.answer('GET', AGENCIES, [CLOSED_AGENCY]);
      expect(request.params.toString()).toBe('city=MAR&active=false');
      expect(page.names).toEqual(['Daoudiate']);
    });

    it('cancels the old request when a filter changes quickly', async () => {
      await load();
      await page.fill({ 'city-filter': 'MAR' });
      const old = page.request('GET', AGENCIES);

      await page.fill({ 'city-filter': 'CAS' });

      expect(old.cancelled).toBe(true);
      await page.answer('GET', AGENCIES, [MAARIF]);
      expect(page.names).toEqual(['Maârif']);
    });

    it('says when nothing matches', async () => {
      await load([]);

      expect(page.element.textContent).toContain(en.agencies.empty);
    });

    it('on an error, tries again', async () => {
      await page.answer('GET', REGIONS, FAKE_REGIONS);
      await page.answer('GET', CITIES, FAKE_CITIES);
      await page.fail('GET', AGENCIES, 503);
      expect(page.alert).toContain(TRANSLATIONS.en.apiErrors.unavailable.title);

      await page.click(en.list.retry);
      await page.answer('GET', AGENCIES, [GUELIZ]);
      expect(page.names).toEqual(['Guéliz']);
    });
  });

  describe('add', () => {
    const NEW = { name: ' Aïn Sebaâ ', address: '5 rue Y', phone: '+212500000009' };

    beforeEach(async () => {
      await load();
      await page.click(en.agencies.add);
    });

    it('offers only the cities of the region, and forgets the city of another region', async () => {
      await page.fill({ region: 'MS' });
      expect(page.options('city')).toEqual([en.agencies.chooseCity, 'Marrakech', 'Safi']);

      await page.fill({ city: 'SAF', region: 'CS' });
      expect(page.options('city')).toEqual([en.agencies.chooseCity, 'Casablanca']);
      expect(page.value('city')).toBe('');
    });

    it('sends one request with the code, then reloads the list', async () => {
      await page.fill({ region: 'CS', city: 'CAS', ...NEW });
      const [submit] = page.buttons(en.agencies.submit);
      submit.click();
      submit.click();
      await page.settle();
      expect(submit.disabled).toBe(true);

      const created = { ...MAARIF, id: 'agency-9', name: 'Aïn Sebaâ' };
      const { request } = await page.answer('POST', AGENCIES, created);
      expect(request.body).toEqual({
        cityCode: 'CAS',
        code: 'CAS-AIN-SEBAA',
        name: 'Aïn Sebaâ',
        address: '5 rue Y',
        phone: '+212500000009',
      });
      expect(page.dialog).toBeNull();
      expect(page.success).toBe(en.agencies.added.replace('{{name}}', 'Aïn Sebaâ'));
      await page.answer('GET', AGENCIES, [created]);
      expect(page.names).toEqual(['Aïn Sebaâ']);
    });

    it('on a 409, says that the name is taken and keeps what was typed', async () => {
      await page.fill({ region: 'CS', city: 'CAS', ...NEW });
      await page.click(en.agencies.submit);
      await page.fail('POST', AGENCIES, 409);

      expect(page.alert).toContain(en.agencies.nameTaken.title);
      expect(page.value('address')).toBe('5 rue Y');
      expect(page.value('city')).toBe('CAS');
    });

    it.each([
      ['name', 'المعاريف', TRANSLATIONS.en.validation.latinName],
      ['name', '', TRANSLATIONS.en.validation.required],
      ['phone', '0500000009', TRANSLATIONS.en.validation.internationalPhone],
      ['city', '', TRANSLATIONS.en.validation.required],
    ])('refuses %s = "%s"', async (field, value, message) => {
      await page.fill({ region: 'CS', city: 'CAS', ...NEW, [field]: value });
      await page.click(en.agencies.submit);

      expect(page.element.querySelector(`#${field}-error`)?.textContent).toBe(message);
      page.backend.expectNone(AGENCIES);
    });
  });

  it('edits only the name, the address and the phone', async () => {
    await load();
    await page.click(`${en.list.edit}, ${NAME}`);
    expect(page.element.querySelector('#city')).toBeNull();

    await page.fill({ name: 'Guéliz Centre' });
    await page.click(en.agencies.save);

    const updated = { ...GUELIZ, name: 'Guéliz Centre' };
    const { request } = await page.answer('PUT', `${AGENCIES}/${GUELIZ.id}`, updated);
    expect(request.body).toEqual({
      name: 'Guéliz Centre',
      address: GUELIZ.address,
      phone: GUELIZ.phone,
    });
    await page.answer('GET', AGENCIES, [updated]);
    expect(page.success).toBe(en.agencies.updated.replace('{{name}}', 'Guéliz Centre'));
  });

  describe('deactivate', () => {
    const ACTIVE = `${AGENCIES}/${GUELIZ.id}/active`;
    const page0 = { content: [], page: 0, size: 1, totalPages: 1 };

    beforeEach(async () => {
      await load();
      await page.click(`${en.list.deactivate}, ${NAME}`);
    });

    async function confirm(label: string): Promise<void> {
      await page.click(label, page.dialog!);
      const { request } = await page.answer('PATCH', ACTIVE, { ...GUELIZ, active: false });
      expect(request.body).toEqual({ active: false });
      expect(page.success).toBe(en.agencies.deactivated.replace('{{name}}', 'Guéliz'));
      await page.answer('GET', AGENCIES, []);
    }

    it('waits for the number of agents', async () => {
      expect(page.buttons(en.list.deactivate, page.dialog!)[0].disabled).toBe(true);
      page.request('GET', STAFF);
    });

    it('with agents, warns and links to them', async () => {
      const { request } = await page.answer('GET', STAFF, { ...page0, totalElements: 3 });
      expect(request.params.toString()).toBe(
        `role=AGENT&agencyId=${GUELIZ.id}&active=true&page=0&size=1`,
      );
      expect(page.alert).toContain(en.agencies.agentsLeft.replace('{{count}}', '3'));

      const link = page.dialog!.querySelector('a')!;
      expect(TestBed.inject(Router).parseUrl(link.getAttribute('href')!).queryParams).toEqual({
        role: 'AGENT',
        agency: GUELIZ.id,
        active: 'true',
      });
      await confirm(en.list.deactivateAnyway);
    });

    it('without agents, does not warn', async () => {
      await page.answer('GET', STAFF, { ...page0, totalElements: 0 });

      expect(page.alert).toBeUndefined();
      await confirm(en.list.deactivate);
    });

    it('when the count fails, says it and never shows 0', async () => {
      await page.fail('GET', STAFF, 503);

      expect(page.alert).toContain(en.agencies.agentsUnknown);
      expect(page.dialog!.textContent).not.toContain('0');
      await confirm(en.list.deactivateAnyway);
    });

    it('stays open when the change fails', async () => {
      await page.answer('GET', STAFF, { ...page0, totalElements: 0 });
      await page.click(en.list.deactivate, page.dialog!);
      await page.fail('PATCH', ACTIVE, 503);

      expect(page.alert).toContain(TRANSLATIONS.en.apiErrors.unavailable.title);
      expect(page.buttons(en.list.deactivate, page.dialog!)[0].disabled).toBe(false);
    });
  });

  it('reactivates without a dialog, once', async () => {
    await load();
    const [button] = page.buttons(`${en.list.reactivate}, Daoudiate, Marrakech`);
    button.click();
    button.click();
    await page.settle();

    expect(page.dialog).toBeNull();
    const url = `${AGENCIES}/${CLOSED_AGENCY.id}/active`;
    const { request } = await page.answer('PATCH', url, { ...CLOSED_AGENCY, active: true });
    expect(request.body).toEqual({ active: true });
    await page.answer('GET', AGENCIES, [GUELIZ]);
    expect(page.success).toBe(en.agencies.reactivated.replace('{{name}}', 'Daoudiate'));
  });
});
