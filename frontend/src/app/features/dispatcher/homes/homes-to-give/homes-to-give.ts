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
import { MAX_WEIGHT_KG, typesTooSmallFor } from '../../../../core/deliveries/home-drivers';
import { HomesApi } from '../../../../core/deliveries/homes-api';
import { HomeParcel } from '../../../../core/deliveries/homes.models';
import { ChangeRequest } from '../../../../core/http/change-request';
import { valueOf } from '../../../../core/http/resource';
import { LanguageService } from '../../../../core/i18n/language.service';
import { Driver, DriverType } from '../../../../core/staff/staff.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { TickAll } from '../../../../shared/parcels/tick-all';
import { ChangeFailureNotice } from '../../../../shared/ui/notice/change-failure-notice';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { DriverSelect } from '../../driver-select/driver-select';
import { CorrectAddress } from '../correct-address/correct-address';
import { HomeTable } from '../home-table/home-table';

/** The dispatcher ticks parcels and chooses the driver who will deliver them, for the first time or again. */
@Component({
  selector: 'app-homes-to-give',
  imports: [
    ChangeFailureNotice,
    CorrectAddress,
    CountedPipe,
    DriverSelect,
    FormRoot,
    HomeTable,
    LocalNumberPipe,
    TickAll,
    TranslocoDirective,
  ],
  providers: [ChangeRequest],
  templateUrl: './homes-to-give.html',
  styleUrls: ['../../panel.scss', '../../../../shared/ui/lines.scss', './homes-to-give.scss'],
})
export class HomesToGive {
  private readonly homesApi = inject(HomesApi);
  protected readonly page = inject(WorkPage);
  protected readonly change = inject(ChangeRequest);
  protected readonly language = inject(LanguageService).current;

  readonly parcels = input.required<readonly HomeParcel[]>();
  readonly drivers = input.required<ResourceRef<Driver[] | undefined>>();
  readonly inputId = input.required<string>();
  /** The parcels already have a driver, who can still change. */
  readonly withDriver = input(false, { transform: booleanAttribute });

  protected readonly maxWeight = MAX_WEIGHT_KG;
  protected readonly specificErrors: SpecificErrors = {
    conflict: 'parcels.conflict',
    invalid: 'dispatcher.driver.refused',
  };
  protected readonly correcting = signal<HomeParcel | null>(null);

  protected readonly selection = new ParcelSelection(
    computed(() => this.parcels().filter(({ addressToCorrect }) => !addressToCorrect)),
  );
  protected readonly heaviest = computed(() =>
    Math.max(
      0,
      ...this.parcels()
        .filter(({ trackingNumber }) => this.selection.ticked().includes(trackingNumber))
        .map(({ weightKg }) => weightKg),
    ),
  );
  protected readonly tooSmall = computed(() => typesTooSmallFor(this.heaviest()));

  private readonly model = signal({ driverId: '' });
  private readonly driver = computed(() =>
    valueOf(this.drivers())?.find(({ id }) => id === this.model().driverId),
  );
  protected readonly hasDrivers = computed(() => (valueOf(this.drivers()) ?? []).length > 0);
  protected readonly giveForm = form(
    this.model,
    (path) => {
      required(path.driverId);
      // A heavier parcel can be ticked after the choice of the driver.
      validate(path.driverId, () => (this.driverTooSmall() ? { kind: 'tooHeavyForDriver' } : null));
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

  private driverTooSmall(): boolean {
    const driver = this.driver();
    const types: readonly DriverType[] = this.tooSmall();
    return driver !== undefined && types.includes(driver.driverType);
  }

  private async give(): Promise<void> {
    this.page.clearMessage();
    const driver = this.driver();
    if (!this.selection.check() || !driver) {
      return;
    }
    const trackingNumbers = this.selection.ticked();
    await this.change.send(this.homesApi.give({ driverId: driver.id, trackingNumbers }), () => {
      this.selection.tickAll(false);
      this.giveForm().reset({ driverId: '' });
      this.page.succeed({
        key: 'dispatcher.homes.done',
        params: { driver: `${driver.firstName} ${driver.lastName}` },
        parcels: trackingNumbers.length,
      });
    });
  }
}
