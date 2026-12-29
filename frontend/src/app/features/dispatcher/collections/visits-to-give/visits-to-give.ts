import {
  booleanAttribute,
  Component,
  computed,
  inject,
  input,
  ResourceRef,
  signal,
} from '@angular/core';
import { form, FormRoot, required, validate } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { DispatchCollectionApi } from '../../../../core/collections/dispatch-collection-api';
import { DispatchVisit } from '../../../../core/collections/dispatch-collection.models';
import { ChangeRequest } from '../../../../core/http/change-request';
import { valueOf } from '../../../../core/http/resource';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Driver, DriverType } from '../../../../core/staff/staff.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { Selection } from '../../../../shared/parcels/selection';
import { TickAll } from '../../../../shared/parcels/tick-all';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { Notice } from '../../../../shared/ui/notice/notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { DriverSelect } from '../../driver-select/driver-select';
import { VisitTable } from '../visit-table/visit-table';

/** The dispatcher ticks visits and chooses the driver who will do them, for the first time or again. */
@Component({
  selector: 'app-visits-to-give',
  imports: [
    ChangeFailureNotice,
    CountedPipe,
    DriverSelect,
    FormRoot,
    LocalNumberPipe,
    Notice,
    TickAll,
    TranslocoDirective,
    VisitTable,
  ],
  providers: [ChangeRequest],
  templateUrl: './visits-to-give.html',
  styleUrls: ['../../panel.scss', '../../../../shared/ui/lines.scss', './visits-to-give.scss'],
})
export class VisitsToGive {
  private readonly collectionApi = inject(DispatchCollectionApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);
  protected readonly language = inject(LanguageService).current;

  readonly visits = input.required<readonly DispatchVisit[]>();
  readonly drivers = input.required<ResourceRef<Driver[] | undefined>>();
  readonly inputId = input.required<string>();
  /** The visits already have a driver, who can still change. */
  readonly withDriver = input(false, { transform: booleanAttribute });

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'parcels.conflict',
    invalid: 'dispatcher.driver.refused',
  };
  protected readonly selection = new Selection(computed(() => this.visits().map(({ id }) => id)));
  /** Too heavy for a motorbike. */
  protected readonly heavy = computed(() =>
    this.visits().some(({ id, moreThan20Kg }) => moreThan20Kg && this.selection.isTicked(id)),
  );
  protected readonly disabledTypes = computed<DriverType[]>(() =>
    this.heavy() ? ['MOTORBIKE'] : [],
  );
  /** The refused visits can leave the list, so the page keeps what it says about them. */
  protected readonly refused = signal<DispatchVisit[]>([]);

  private readonly model = signal({ driverId: '' });
  private readonly driver = computed(() =>
    valueOf(this.drivers())?.find(({ id }) => id === this.model().driverId),
  );
  protected readonly hasDrivers = computed(() => (valueOf(this.drivers()) ?? []).length > 0);
  protected readonly giveForm = form(
    this.model,
    (path) => {
      required(path.driverId);
      // A heavy visit can be ticked after the choice of the driver.
      validate(path.driverId, () =>
        this.heavy() && this.driver()?.driverType === 'MOTORBIKE'
          ? { kind: 'tooHeavyForDriver' }
          : null,
      );
    },
    {
      submission: {
        action: () => this.give(),
        onInvalid: (field) => {
          this.selection.check();
          field.driverId().focusBoundControl();
        },
      },
    },
  );

  private async give(): Promise<void> {
    this.page.clearMessage();
    this.refused.set([]);
    const driver = this.driver();
    if (!this.selection.check() || !driver) {
      return;
    }
    const collectionIds = this.selection.ticked();
    await this.change.send(this.collectionApi.give({ driverId: driver.id, collectionIds }), () => {
      this.selection.tickAll(false);
      this.giveForm().reset({ driverId: '' });
      this.page.succeed({
        key: 'dispatcher.collections.done',
        params: { driver: `${driver.firstName} ${driver.lastName}` },
        visits: collectionIds.length,
      });
    });
    this.showRefused(this.change.failure()?.refusedCollections ?? []);
  }

  private showRefused(ids: readonly string[]): void {
    if (ids.length > 0) {
      this.refused.set(this.visits().filter(({ id }) => ids.includes(id)));
      this.change.failure.set(null);
      this.page.reload();
    }
  }
}
