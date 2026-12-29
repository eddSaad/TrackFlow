import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverCollectionApi } from '../../../../core/collections/driver-collection-api';
import { Collected, VisitFailure } from '../../../../core/collections/driver-collection.models';
import { latestValue } from '../../../../core/http/latest-value';
import { CityNames } from '../../../../core/network/city-names';
import { VisitTimeText } from '../../../../shared/collections/visit-time-text';
import { FocusOnShow } from '../../../../shared/focus-on-show';
import { ErrorNotice } from '../../../../shared/ui/notice/error-notice';
import { Message } from '../../../../shared/ui/success-message/success-message';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { BottomAction } from '../../bottom-action';
import { ContactLinks } from '../../contact-links';
import { LOAD_ERRORS, VISIT_ERRORS } from '../../driver-errors';
import { COLLECTIONS_URL } from '../../driver-home';
import { LastAction } from '../../last-action';
import { CollectForm } from './collect-form';
import { CollectedParcelCard } from './collected-parcel-card';
import { NotCollectedDialog } from './not-collected-dialog';

/** One visit to the home of a sender: the address, then the form at the door, then the number of the parcel. */
@Component({
  selector: 'app-visit',
  imports: [
    BottomAction,
    CollectedParcelCard,
    CollectForm,
    ContactLinks,
    ErrorNotice,
    FocusOnShow,
    NotCollectedDialog,
    RouterLink,
    TranslocoDirective,
    VisitTimeText,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './visit.html',
  styleUrls: ['../../../../shared/ui/lines.scss', '../../door.scss', '../../pair.scss'],
})
export class VisitPage {
  private readonly collectionApi = inject(DriverCollectionApi);
  private readonly router = inject(Router);
  private readonly lastAction = inject(LastAction);
  protected readonly cities = inject(CityNames);

  /** Bound to the route parameter. */
  readonly id = input.required<string>();

  protected readonly listUrl = COLLECTIONS_URL;
  protected readonly loadErrors = LOAD_ERRORS;
  protected readonly goneErrors = VISIT_ERRORS;

  protected readonly lists = rxResource({ stream: () => this.collectionApi.collections() });
  protected readonly collections = latestValue(this.lists);
  /** Undefined when the driver does not have this visit, or no longer. */
  protected readonly visit = computed(() =>
    this.collections()?.planned.find(({ id }) => id === this.id()),
  );

  protected readonly collecting = linkedSignal({ source: this.id, computation: () => false });
  /** The driver came back from the form, whose button is gone. */
  protected readonly returned = signal(false);
  protected readonly collected = signal<Collected | null>(null);
  /** Reason to suggest in the dialog, or an empty text. Null while the dialog is closed. */
  protected readonly failing = signal<VisitFailure | '' | null>(null);

  protected finish(message: Message): void {
    this.lastAction.keep(message);
    // The back button must not return to a visit that is done.
    void this.router.navigateByUrl(COLLECTIONS_URL, { replaceUrl: true });
  }

  protected reload(page: WorkPage): void {
    this.failing.set(null);
    page.reload();
  }
}
