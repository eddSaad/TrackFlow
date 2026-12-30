import { PageForTests } from '../../shared/testing/page.testing';
import { AgenciesPage } from './agencies/agencies';
import { StaffListPage } from './staff/staff';
import { StatisticsPage } from './statistics/statistics';

export function openAdminPage(url: string): Promise<PageForTests> {
  return PageForTests.open(url, [
    { path: 'admin/agencies', component: AgenciesPage },
    { path: 'admin/staff', component: StaffListPage },
    { path: 'admin/statistics', component: StatisticsPage },
  ]);
}
