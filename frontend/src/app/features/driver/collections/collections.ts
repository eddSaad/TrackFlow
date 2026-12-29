import { afterNextRender, Component, computed, inject, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverCollectionApi } from '../../../core/collections/driver-collection-api';
import { PlannedVisit } from '../../../core/collections/driver-collection.models';
import { latestValue } from '../../../core/http/latest-value';
import { LanguageService } from '../../../core/i18n/language.service';
import { HalfDayHours } from '../../../shared/collections/half-day-hours';
import { LocalDayPipe, LocalNumberPipe } from '../../../shared/format/locale-format.pipes';
import { Badge } from '../../../shared/ui/badge/badge';
import { Icon } from '../../../shared/ui/icon/icon';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { LOAD_ERRORS } from '../driver-errors';
import { COLLECTIONS_URL } from '../driver-home';
import { LastAction } from '../last-action';

/** The home collections of the driver: where to go, and what to bring back. */
@Component({
  selector: 'app-collections',
  imports: [
    Badge,
    HalfDayHours,
    Icon,
    LocalDayPipe,
    LocalNumberPipe,
    RouterLink,
    TranslocoDirective,
    WorkPage,
  ],
  templateUrl: './collections.html',
  styleUrls: ['../parcel-cards.scss', './collections.scss'],
})
export class CollectionsPage {
  private readonly collectionApi = inject(DriverCollectionApi);
  private readonly page = viewChild.required(WorkPage);
  protected readonly language = inject(LanguageService).current;

  protected readonly url = COLLECTIONS_URL;
  protected readonly loadErrors = LOAD_ERRORS;
  protected readonly lists = rxResource({ stream: () => this.collectionApi.collections() });
  protected readonly collections = latestValue(this.lists);
  protected readonly days = computed(() => byDay(this.collections()?.planned ?? []));

  constructor() {
    const message = inject(LastAction).take();
    if (message) {
      afterNextRender(() => this.page().succeed(message));
    }
  }
}

/** Each group keeps the order of the backend, which sorts the visits by time. */
function byDay(visits: readonly PlannedVisit[]) {
  return groupsOf(visits, ({ visitDay }) => visitDay).map(({ key: day, visits: ofDay }) => ({
    day,
    halfDays: groupsOf(ofDay, ({ halfDay }) => halfDay),
  }));
}

function groupsOf<K>(visits: readonly PlannedVisit[], keyOf: (visit: PlannedVisit) => K) {
  return [...new Set(visits.map(keyOf))].map((key) => ({
    key,
    visits: visits.filter((visit) => keyOf(visit) === key),
  }));
}
