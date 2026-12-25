import { Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Params, Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { forkJoin, Observable } from 'rxjs';
import { toApiError } from '../../../core/http/api-error';
import { LanguageService } from '../../../core/i18n/language.service';
import { NetworkApi } from '../../../core/network/network-api';
import { nameOf, toPlaceOptions } from '../../../core/network/place-names';
import { StaffApi } from '../../../core/staff/staff-api';
import { EMPLOYEE_ROLES, StaffMember, staffState } from '../../../core/staff/staff.models';
import { Icon } from '../../../shared/ui/icon/icon';
import { ErrorNotice, SpecificErrors } from '../../../shared/ui/notice/error-notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { SelectOption } from '../../../shared/ui/select-field/select-field';
import { SuccessMessage } from '../../../shared/ui/success-message/success-message';
import { DeactivateDialog } from '../deactivate-dialog/deactivate-dialog';
import { ActiveFilter } from '../list/active-filter';
import { FilterSelect } from '../list/filter-select';
import { latestValue } from '../../../core/http/latest-value';
import { ListActions } from '../list/list-actions';
import { StateBadge } from '../list/state-badge';
import { StaffForm } from './staff-form/staff-form';
import { toActive, toPageNumber, toRole, toText } from './staff-query';

type OpenDialog =
  | { kind: 'add' }
  | { kind: 'edit'; member: StaffMember }
  | { kind: 'deactivate'; member: StaffMember; request: Observable<StaffMember> };

@Component({
  selector: 'app-staff-list',
  imports: [
    ActiveFilter,
    DeactivateDialog,
    ErrorNotice,
    FilterSelect,
    Icon,
    PageHeader,
    StaffForm,
    StateBadge,
    SuccessMessage,
    TranslocoDirective,
  ],
  providers: [ListActions],
  templateUrl: './staff.html',
  styleUrls: ['../list/list.scss', '../../../shared/ui/table/table.scss'],
})
export class StaffListPage {
  private readonly staffApi = inject(StaffApi);
  private readonly networkApi = inject(NetworkApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly language = inject(LanguageService).current;
  protected readonly actions = inject(ListActions);

  // Bound to the query parameters, so that Back and Reload keep the filters.
  readonly role = input(null, { transform: toRole });
  readonly city = input('', { transform: toText });
  readonly active = input(null, { transform: toActive });
  readonly agency = input('', { transform: toText });
  readonly page = input(1, { transform: toPageNumber });

  protected readonly stateOf = staffState;
  protected readonly dialog = signal<OpenDialog | null>(null);
  protected readonly listErrors: SpecificErrors = { notFound: 'admin.errors.notFound' };
  protected readonly actionErrors: SpecificErrors = {
    ...this.listErrors,
    conflict: 'admin.staff.invitationRefused',
  };

  protected readonly network = rxResource({
    stream: () =>
      forkJoin({ cities: this.networkApi.cities(), agencies: this.networkApi.agencies() }),
  });
  protected readonly staff = rxResource({
    params: () => ({
      filter: {
        role: this.role(),
        agencyId: this.agency(),
        cityCode: this.city(),
        active: this.active(),
      },
      page: this.page() - 1,
    }),
    stream: ({ params }) => this.staffApi.search(params.filter, params.page),
  });
  protected readonly shownStaff = latestValue(this.staff);

  protected readonly loadError = computed(() => {
    const error = this.network.error() ?? this.staff.error();
    return error ? toApiError(error) : null;
  });
  private readonly cities = computed(() =>
    this.network.hasValue() ? this.network.value().cities : [],
  );
  protected readonly cityOptions = computed(() => toPlaceOptions(this.cities(), this.language()));

  protected roleOptions(translate: (key: string) => string): SelectOption[] {
    return EMPLOYEE_ROLES.map((role) => ({ value: role, label: translate(`roles.${role}`) }));
  }

  protected cityName(code: string): string {
    return nameOf(code, this.cities(), this.language());
  }

  protected agencyName(id: string): string | undefined {
    const agencies = this.network.hasValue() ? this.network.value().agencies : [];
    return agencies.find((agency) => agency.id === id)?.name;
  }

  protected fullName({ firstName, lastName }: StaffMember): string {
    return `${firstName} ${lastName}`;
  }

  /** A new filter goes back to the first page. */
  protected filterBy(params: Params): void {
    this.openPage(1, params);
  }

  protected openPage(page: number, params: Params = {}): void {
    this.actions.clear();
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ...params, page: page > 1 ? page : null },
      queryParamsHandling: 'merge',
    });
  }

  /** The number in the URL can be after the last page. */
  protected previousPage(totalPages: number): number {
    return Math.max(1, Math.min(this.page() - 1, totalPages));
  }

  protected retry(): void {
    if (this.network.error()) {
      this.network.reload();
    }
    if (this.staff.error()) {
      this.staff.reload();
    }
  }

  protected open(dialog: OpenDialog): void {
    this.actions.clear();
    this.dialog.set(dialog);
  }

  protected changeActive(member: StaffMember): void {
    if (member.active) {
      this.open({
        kind: 'deactivate',
        member,
        request: this.staffApi.setActive(member.id, false),
      });
    } else {
      void this.actions.run(
        this.staffApi.setActive(member.id, true),
        { key: 'admin.staff.reactivated', params: { name: this.fullName(member) } },
        () => this.staff.reload(),
      );
    }
  }

  protected inviteAgain(member: StaffMember): void {
    void this.actions.run(
      this.staffApi.sendInvitation(member.id),
      { key: 'admin.staff.invited', params: { email: member.email } },
      () => this.staff.reload(),
    );
  }

  /** After a change made in the dialog. */
  protected finish(result: 'added' | 'updated' | 'deactivated', member: StaffMember): void {
    this.dialog.set(null);
    this.actions.succeed(`admin.staff.${result}`, {
      name: this.fullName(member),
      email: member.email,
    });
    this.staff.reload();
  }
}
