import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { forkJoin } from 'rxjs';
import { toApiError } from '../../../core/http/api-error';
import { LanguageService } from '../../../core/i18n/language.service';
import { NetworkApi } from '../../../core/network/network-api';
import { Agency } from '../../../core/network/network.models';
import { nameOf, toPlaceOptions } from '../../../core/network/place-names';
import { Icon } from '../../../shared/ui/icon/icon';
import { ErrorNotice, SpecificErrors } from '../../../shared/ui/notice/error-notice';
import { PageHeader } from '../../../shared/ui/page-header/page-header';
import { SuccessMessage } from '../../../shared/ui/success-message/success-message';
import { ActiveFilter } from '../list/active-filter';
import { FilterSelect } from '../list/filter-select';
import { latestValue } from '../../../core/http/latest-value';
import { ListActions } from '../list/list-actions';
import { StateBadge } from '../list/state-badge';
import { AgencyDeactivation } from './agency-deactivation/agency-deactivation';
import { AgencyForm } from './agency-form/agency-form';

type OpenDialog =
  { kind: 'add' } | { kind: 'edit'; agency: Agency } | { kind: 'deactivate'; agency: Agency };

@Component({
  selector: 'app-agencies',
  imports: [
    ActiveFilter,
    AgencyDeactivation,
    AgencyForm,
    ErrorNotice,
    FilterSelect,
    Icon,
    PageHeader,
    StateBadge,
    SuccessMessage,
    TranslocoDirective,
  ],
  providers: [ListActions],
  templateUrl: './agencies.html',
  styleUrls: ['../list/list.scss', '../../../shared/ui/table/table.scss'],
})
export class AgenciesPage {
  private readonly networkApi = inject(NetworkApi);
  private readonly language = inject(LanguageService).current;
  protected readonly actions = inject(ListActions);

  protected readonly city = signal('');
  protected readonly active = signal<boolean | null>(null);
  protected readonly dialog = signal<OpenDialog | null>(null);
  protected readonly specificErrors: SpecificErrors = { notFound: 'admin.errors.notFound' };

  protected readonly places = rxResource({
    stream: () =>
      forkJoin({ regions: this.networkApi.regions(), cities: this.networkApi.cities() }),
  });
  protected readonly agencies = rxResource({
    params: () => ({ city: this.city(), active: this.active() }),
    stream: ({ params }) => this.networkApi.agencies(params),
  });
  protected readonly shownAgencies = latestValue(this.agencies);

  protected readonly loadError = computed(() => {
    const error = this.places.error() ?? this.agencies.error();
    return error ? toApiError(error) : null;
  });
  private readonly cities = computed(() =>
    this.places.hasValue() ? this.places.value().cities : [],
  );
  protected readonly cityOptions = computed(() => toPlaceOptions(this.cities(), this.language()));

  protected cityName(code: string): string {
    return nameOf(code, this.cities(), this.language());
  }

  protected retry(): void {
    if (this.places.error()) {
      this.places.reload();
    }
    if (this.agencies.error()) {
      this.agencies.reload();
    }
  }

  protected open(dialog: OpenDialog): void {
    this.actions.clear();
    this.dialog.set(dialog);
  }

  protected changeActive(agency: Agency): void {
    if (agency.active) {
      this.open({ kind: 'deactivate', agency });
    } else {
      void this.actions.run(
        this.networkApi.setAgencyActive(agency.id, true),
        { key: 'admin.agencies.reactivated', params: { name: agency.name } },
        () => this.agencies.reload(),
      );
    }
  }

  /** After a change made in the dialog. */
  protected finish(result: 'added' | 'updated' | 'deactivated', { name }: Agency): void {
    this.dialog.set(null);
    this.actions.succeed(`admin.agencies.${result}`, { name });
    this.agencies.reload();
  }
}
