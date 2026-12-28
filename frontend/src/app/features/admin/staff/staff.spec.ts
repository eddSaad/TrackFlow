import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { TRANSLATIONS } from '../../../core/i18n/translations.testing';
import { CLOSED_AGENCY, FAKE_CITIES, GUELIZ, MAARIF } from '../../../core/network/network.testing';
import { fakeMember, fakePage } from '../../../core/staff/staff.testing';
import { PageForTests } from '../../../shared/testing/page.testing';
import { openAdminPage } from '../admin-page.testing';

const CITIES = '/v1/api/network/cities';
const AGENCIES = '/v1/api/network/admin/agencies';
const STAFF = '/v1/api/staff';
const en = TRANSLATIONS.en.admin;
const errors = TRANSLATIONS.en.apiErrors;

const SARA = fakeMember();
const INVITED = fakeMember({ id: 'staff-2', firstName: 'Imane', activated: false });
const DEACTIVATED = fakeMember({ id: 'staff-3', firstName: 'Amine', active: false });

describe('StaffListPage', () => {
  let page: PageForTests;

  afterEach(() => page.backend.verify());

  /** Opens the page and returns the query sent for the staff. */
  async function open(url = '/admin/staff', result = fakePage([SARA])): Promise<string> {
    page = await openAdminPage(url);
    await page.answer('GET', CITIES, FAKE_CITIES);
    await page.answer('GET', AGENCIES, [GUELIZ, MAARIF, CLOSED_AGENCY]);
    return answerStaff(result);
  }

  async function answerStaff(result = fakePage([SARA])): Promise<string> {
    const { request } = await page.answer('GET', STAFF, result);
    return request.params.toString();
  }

  const url = () => TestBed.inject(Router).url;
  const actionsOf = (row: Element) =>
    [...row.querySelectorAll('button')].map((button) => button.textContent?.trim());

  describe('table', () => {
    it('shows the state and the actions of each employee, and none for an admin', async () => {
      const admin = fakeMember({ id: 'staff-4', role: 'ADMIN', agencyId: null, cityCode: null });
      await open('/admin/staff', fakePage([SARA, INVITED, DEACTIVATED, admin]));
      const { edit, deactivate, reactivate } = en.list;

      const states = page.rows.map((row) => row.querySelector('app-state-badge')?.textContent);
      expect(states.map((state) => state?.trim())).toEqual([
        en.states.ACTIVE,
        en.states.INVITED,
        en.states.DEACTIVATED,
        en.states.ACTIVE,
      ]);
      expect(page.rows.map(actionsOf)).toEqual([
        [edit, deactivate],
        [edit, en.staff.inviteAgain, deactivate],
        [edit, reactivate],
        [],
      ]);
    });

    it('shows where each employee works', async () => {
      await open(
        '/admin/staff',
        fakePage([
          SARA,
          fakeMember({ id: 'old', agencyId: null, cityCode: null }),
          fakeMember({ id: 'd', role: 'DISPATCHER', agencyId: null, cityCode: 'CAS' }),
          fakeMember({
            id: 'v',
            role: 'DELIVERY_PERSON',
            agencyId: null,
            cityCode: 'SAF',
            driverType: 'VAN',
          }),
        ]),
      );
      const cell = (row: number, column: number) =>
        page.rows[row].children[column].textContent?.replace(/\s+/g, ' ').trim();

      expect(cell(0, 2)).toBe('Guéliz Marrakech');
      expect(cell(1, 2)).toBe(en.staff.noAgency);
      expect(cell(2, 2)).toBe(`${en.staff.warehouse} Casablanca`);
      expect(cell(3, 2)).toBe(`${en.staff.warehouse} Safi`);
      expect(cell(3, 1)).toBe('Delivery driver Van');
    });

    it('says when nothing matches, and tries again after an error', async () => {
      page = await openAdminPage('/admin/staff');
      expect(page.element.textContent).toContain(en.list.loading);
      await page.answer('GET', CITIES, FAKE_CITIES);
      await page.answer('GET', AGENCIES, []);
      await page.fail('GET', STAFF, 503);
      expect(page.alert).toContain(errors.unavailable.title);

      await page.click(en.list.retry);
      await answerStaff(fakePage([], { totalPages: 0 }));
      expect(page.element.textContent).toContain(en.staff.empty);
    });
  });

  describe('filters and pages', () => {
    it('reads the filters and the page from the URL', async () => {
      const query = await open(
        '/admin/staff?role=AGENT&city=MAR&active=true&agency=agency-1&page=2',
        fakePage([SARA], { page: 1, totalPages: 2 }),
      );

      expect(query).toBe('role=AGENT&agencyId=agency-1&cityCode=MAR&active=true&page=1&size=20');
      expect(page.value('role-filter')).toBe('AGENT');
      expect(page.value('city-filter')).toBe('MAR');
      expect(page.element.querySelector('[aria-pressed=true]')?.textContent?.trim()).toBe(
        en.list.active,
      );
      expect(page.element.querySelector('.agency-filter')?.textContent).toContain('Guéliz');
    });

    it('ignores the values that mean nothing', async () => {
      expect(await open('/admin/staff?role=KING&active=maybe&page=-3')).toBe('page=0&size=20');
    });

    it('writes a new filter in the URL and goes back to the first page', async () => {
      await open('/admin/staff?page=2', fakePage([SARA], { page: 1, totalPages: 3 }));

      await page.fill({ 'role-filter': 'DISPATCHER' });
      expect(url()).toBe('/admin/staff?role=DISPATCHER');
      expect(await answerStaff()).toBe('role=DISPATCHER&page=0&size=20');

      await page.click(en.list.deactivated);
      expect(url()).toBe('/admin/staff?role=DISPATCHER&active=false');
      expect(await answerStaff()).toBe('role=DISPATCHER&active=false&page=0&size=20');
    });

    it('removes the agency filter only', async () => {
      await open('/admin/staff?role=AGENT&agency=agency-1');

      await page.click(en.staff.removeAgencyFilter);

      expect(url()).toBe('/admin/staff?role=AGENT');
      await answerStaff();
      expect(page.element.querySelector('.agency-filter')).toBeNull();
    });

    it('moves between the pages', async () => {
      await open('/admin/staff?role=AGENT', fakePage([SARA], { totalElements: 30, totalPages: 2 }));
      expect(page.buttons(TRANSLATIONS.en.pages.previous)[0].disabled).toBe(true);
      expect(page.element.textContent).toContain(en.staff.count.replace('{{count}}', '30'));

      await page.click(TRANSLATIONS.en.pages.next);
      expect(url()).toBe('/admin/staff?role=AGENT&page=2');
      const second = { page: 1, totalElements: 30, totalPages: 2 };
      expect(await answerStaff(fakePage([INVITED], second))).toContain('page=1');
      expect(page.buttons(TRANSLATIONS.en.pages.next)[0].disabled).toBe(true);

      await page.click(TRANSLATIONS.en.pages.previous);
      expect(url()).toBe('/admin/staff?role=AGENT');
      await answerStaff();
    });

    it('goes back from a page that no longer exists', async () => {
      await open('/admin/staff?page=9', fakePage([], { page: 8, totalPages: 2 }));

      await page.click(TRANSLATIONS.en.pages.previous);

      expect(url()).toBe('/admin/staff?page=2');
      await answerStaff();
    });

    it('cancels the old request when a filter changes quickly', async () => {
      await open();
      await page.fill({ 'city-filter': 'MAR' });
      const old = page.request('GET', STAFF);

      await page.fill({ 'city-filter': 'CAS' });

      expect(old.cancelled).toBe(true);
      expect(await answerStaff(fakePage([INVITED]))).toContain('cityCode=CAS');
      expect(page.names).toEqual(['Imane Alami']);
    });
  });

  describe('add', () => {
    const PERSON = {
      'first-name': ' Karim ',
      'last-name': 'Alami',
      'id-number': 'BK123456',
      email: 'karim@example.com',
      phone: '+212600000010',
    };
    const BODY = {
      firstName: 'Karim',
      lastName: 'Alami',
      idType: 'CIN',
      idNumber: 'BK123456',
      email: 'karim@example.com',
      phone: '+212600000010',
    };

    beforeEach(async () => {
      await open();
      await page.click(en.staff.add);
    });

    async function submit(): Promise<unknown> {
      await page.click(en.staff.submit);
      return page.request('POST', STAFF).request.body;
    }

    it('sends the agency of an agent, and not the city', async () => {
      await page.fill({ ...PERSON, 'work-city': 'MAR' });
      expect(page.options('agency')).toEqual([en.staff.chooseAgency, 'Guéliz']);
      await page.fill({ agency: 'agency-1' });

      expect(await submit()).toEqual({ ...BODY, role: 'AGENT', agencyId: 'agency-1' });
    });

    it('sends the city of a dispatcher, even after choosing an agency', async () => {
      await page.fill({ ...PERSON, 'work-city': 'MAR', agency: 'agency-1' });
      await page.choose('DISPATCHER');

      expect(await submit()).toEqual({ ...BODY, role: 'DISPATCHER', cityCode: 'MAR' });
    });

    it('sends the city and the type of a driver', async () => {
      await page.choose('DELIVERY_PERSON');
      await page.fill({ ...PERSON, 'id-type': 'PASSPORT', 'work-city': 'CAS' });
      await page.choose('VAN');

      expect(await submit()).toEqual({
        ...BODY,
        idType: 'PASSPORT',
        role: 'DELIVERY_PERSON',
        cityCode: 'CAS',
        driverType: 'VAN',
      });
    });

    it('asks for the agency again when the city changes', async () => {
      await page.fill({ ...PERSON, 'work-city': 'MAR', agency: 'agency-1' });
      await page.fill({ 'work-city': 'CAS' });
      await page.click(en.staff.submit);

      expect(page.element.querySelector('#agency-error')).not.toBeNull();
      page.backend.expectNone(STAFF);
    });

    it('asks for the type of a driver', async () => {
      await page.choose('DELIVERY_PERSON');
      await page.fill({ ...PERSON, 'work-city': 'CAS' });
      await page.click(en.staff.submit);

      expect(page.element.querySelector('#driver-type-error')).not.toBeNull();
      page.backend.expectNone(STAFF);
    });

    it('sends one request on a double click, then says that the invitation is on its way', async () => {
      await page.fill({ ...PERSON, 'work-city': 'MAR', agency: 'agency-1' });
      const [button] = page.buttons(en.staff.submit);
      button.click();
      button.click();
      await page.settle();

      const karim = fakeMember({ firstName: 'Karim', email: 'karim@example.com' });
      await page.answer('POST', STAFF, karim);

      expect(page.dialog).toBeNull();
      expect(page.success).toBe(
        'Karim Alami was added. An invitation is on its way to karim@example.com.',
      );
      await answerStaff(fakePage([karim]));
      expect(page.names).toEqual(['Karim Alami']);
    });

    it.each([
      [409, en.staff.alreadyUsed.title],
      [503, errors.unavailable.title],
    ])('on a %i, keeps the dialog and everything typed', async (status, title) => {
      await page.fill({ ...PERSON, 'work-city': 'MAR', agency: 'agency-1' });
      await page.click(en.staff.submit);
      await page.fail('POST', STAFF, status);

      expect(page.alert).toContain(title);
      expect(page.dialog!.open).toBe(true);
      const typed = { ...PERSON, 'work-city': 'MAR', agency: 'agency-1' };
      for (const [id, value] of Object.entries(typed)) {
        expect(page.value(id)).toBe(value);
      }
      expect(page.buttons(en.staff.submit)[0].disabled).toBe(false);
    });
  });

  describe('edit', () => {
    it('sends neither the role, the ID nor the email', async () => {
      await open();
      await page.click(`${en.list.edit}, Sara Alami`);
      expect(page.element.querySelector('#email, #id-number, #role, [type=radio]')).toBeNull();
      expect(page.value('agency')).toBe('agency-1');

      await page.fill({ phone: '0600000099' });
      await page.click(en.staff.save);

      const { request } = await page.answer('PUT', `${STAFF}/${SARA.id}`, SARA);
      expect(request.body).toEqual({
        firstName: 'Sara',
        lastName: 'Alami',
        phone: '0600000099',
        agencyId: 'agency-1',
      });
      await answerStaff();
    });

    it('makes the admin choose an agency for an agent without one', async () => {
      const member = fakeMember({ agencyId: null, cityCode: null });
      await open('/admin/staff', fakePage([member]));
      await page.click(`${en.list.edit}, Sara Alami`);
      expect(page.alert).toBeUndefined();
      await page.click(en.staff.save);
      expect(page.element.querySelector('#agency-error')).not.toBeNull();

      await page.fill({ 'work-city': 'MAR', agency: 'agency-1' });
      await page.click(en.staff.save);
      expect(page.request('PUT', `${STAFF}/${member.id}`).request.body).toMatchObject({
        agencyId: 'agency-1',
      });
    });

    it('says that the agency is deactivated, and saves only with an active one', async () => {
      const member = fakeMember({ agencyId: CLOSED_AGENCY.id, cityCode: null });
      await open('/admin/staff', fakePage([member]));
      await page.click(`${en.list.edit}, Sara Alami`);

      expect(page.alert).toContain(en.staff.agencyClosed.replace('{{name}}', 'Daoudiate'));
      expect(page.alert).toContain(en.staff.agencyClosedText);
      expect(page.value('work-city')).toBe('MAR');
      expect(page.options('agency')).toEqual([en.staff.chooseAgency, 'Guéliz']);
      await page.click(en.staff.save);
      expect(page.element.querySelector('#agency-error')).not.toBeNull();
      page.backend.expectNone(`${STAFF}/${member.id}`);

      await page.fill({ agency: 'agency-1' });
      expect(page.alert).toBeUndefined();
      await page.click(en.staff.save);
      expect(page.request('PUT', `${STAFF}/${member.id}`).request.body).toMatchObject({
        agencyId: 'agency-1',
      });
    });
  });

  describe('state', () => {
    it('sends the invitation again', async () => {
      await open('/admin/staff', fakePage([INVITED]));

      await page.click(`${en.staff.inviteAgain}, Imane Alami`);
      await page.answer('POST', `${STAFF}/${INVITED.id}/invitation`, null);

      expect(page.success).toContain(INVITED.email);
      await answerStaff();
    });

    it('on a 409, explains it and reloads the list', async () => {
      await open('/admin/staff', fakePage([INVITED]));

      await page.click(`${en.staff.inviteAgain}, Imane Alami`);
      await page.fail('POST', `${STAFF}/${INVITED.id}/invitation`, 409);

      expect(page.alert).toContain(en.staff.invitationRefused.title);
      await answerStaff(fakePage([{ ...INVITED, activated: true }]));
      expect(page.rows[0].textContent).toContain(en.states.ACTIVE);
    });

    it('asks before deactivating', async () => {
      await open();
      await page.click(`${en.list.deactivate}, Sara Alami`);
      expect(page.dialog!.textContent).toContain(en.staff.deactivateText);
      page.backend.expectNone(`${STAFF}/${SARA.id}/active`);

      await page.click(en.list.deactivate, page.dialog!);
      const off = { ...SARA, active: false };
      const { request } = await page.answer('PATCH', `${STAFF}/${SARA.id}/active`, off);
      expect(request.body).toEqual({ active: false });
      await answerStaff(fakePage([off]));
      expect(page.success).toBe(en.staff.deactivated.replace('{{name}}', 'Sara Alami'));
    });

    it('reactivates without a dialog', async () => {
      await open('/admin/staff', fakePage([DEACTIVATED]));

      await page.click(`${en.list.reactivate}, Amine Alami`);

      expect(page.dialog).toBeNull();
      await page.answer('PATCH', `${STAFF}/${DEACTIVATED.id}/active`, DEACTIVATED);
      await answerStaff();
      expect(page.success).toBe(en.staff.reactivated.replace('{{name}}', 'Amine Alami'));
    });
  });
});
