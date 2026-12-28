import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { latestValue } from '../../../core/http/latest-value';
import { apiErrorOf } from '../../../core/http/resource';
import { LanguageService } from '../../../core/i18n/language.service';
import { CityNames } from '../../../core/network/city-names';
import { CustomerShipmentApi } from '../../../core/shipments/customer-shipment-api';
import {
  SentShipments,
  SHIPMENT_GROUPS,
  ShipmentGroup,
} from '../../../core/shipments/customer-shipment.models';
import { LocalNumberPipe } from '../../../shared/format/locale-format.pipes';
import { Choice, ChoiceButtons } from '../../../shared/ui/choice-buttons/choice-buttons';
import { ErrorNotice, SpecificErrors } from '../../../shared/ui/notice/error-notice';
import { Notice } from '../../../shared/ui/notice/notice';
import { toPageNumber } from '../../../shared/ui/pages/page-number';
import { Pages } from '../../../shared/ui/pages/pages';
import { toGroup } from './shipments-query';
import { ShipmentsTable } from './shipments-table/shipments-table';
import { TakeBackList } from './take-back-list/take-back-list';

/** The parcels that the customer sent, and the ones that wait for the customer at an agency. */
@Component({
  selector: 'app-shipments',
  imports: [
    ChoiceButtons,
    ErrorNotice,
    Notice,
    Pages,
    ShipmentsTable,
    TakeBackList,
    TranslocoDirective,
  ],
  providers: [CityNames],
  templateUrl: './shipments.html',
  styleUrl: './shipments.scss',
})
export class ShipmentsPage {
  private readonly api = inject(CustomerShipmentApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly language = inject(LanguageService).current;
  private readonly localNumber = new LocalNumberPipe();

  // Bound to the query parameters, so that Back and Reload keep the filter and the page.
  readonly group = input('ALL', { transform: toGroup });
  readonly page = input(1, { transform: toPageNumber });

  protected readonly errors: SpecificErrors = { unavailable: 'customer.shipments.unavailable' };
  protected readonly shipments = rxResource({
    params: () => ({ group: this.group(), page: this.page() - 1 }),
    stream: ({ params }) => this.api.search(params.group, params.page),
  });
  protected readonly shown = latestValue(this.shipments);
  protected readonly error = computed(() => apiErrorOf(this.shipments));

  constructor() {
    inject(CityNames); // asks for the names now, not after the parcels
  }

  protected groupChoices(
    { all, onTheWay, delivered, returnedOrCanceled }: SentShipments['counts'],
    translate: (key: string) => string,
  ): Choice<ShipmentGroup>[] {
    const counts: Record<ShipmentGroup, number> = {
      ALL: all,
      ON_THE_WAY: onTheWay,
      DELIVERED: delivered,
      RETURNED_OR_CANCELED: returnedOrCanceled,
    };
    return SHIPMENT_GROUPS.map((value) => ({
      value,
      label: `${translate(`groups.${value}`)} (${this.localNumber.transform(counts[value], this.language())})`,
    }));
  }

  /** Another group starts at its first page. */
  protected open(group: ShipmentGroup, page = 1): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { group: group === 'ALL' ? null : group, page: page > 1 ? page : null },
    });
  }
}
