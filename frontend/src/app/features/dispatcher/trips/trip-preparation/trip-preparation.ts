import { Component, computed, inject, input, ResourceRef, signal } from '@angular/core';
import { form, FormRoot, required, schema } from '@angular/forms/signals';
import { TranslocoDirective } from '@jsverse/transloco';
import { valueOf } from '../../../../core/http/resource';
import { LanguageService } from '../../../../core/i18n/language.service';
import { CityNames } from '../../../../core/network/city-names';
import { Driver } from '../../../../core/staff/staff.models';
import { DispatchApi } from '../../../../core/transports/dispatch-api';
import { Destination, NewTrip, Trip } from '../../../../core/transports/transport.models';
import { CountedPipe } from '../../../../shared/format/counted.pipe';
import { LocalNumberPipe } from '../../../../shared/format/locale-format.pipes';
import { ParcelSelection } from '../../../../shared/parcels/parcel-selection';
import { TickAll } from '../../../../shared/parcels/tick-all';
import { ConfirmDialog } from '../../../../shared/ui/confirm-dialog/confirm-dialog';
import { SpecificErrors } from '../../../../shared/ui/notice/error-notice';
import { WorkPage } from '../../../../shared/ui/work-page/work-page';
import { DriverSelect } from '../../driver-select/driver-select';
import { totalWeight } from '../../total-weight';
import { TripTable } from '../trip-table/trip-table';

const tripSchema = schema<{ driverId: string }>((path) => required(path.driverId));

/** The parcels waiting for a trip to one city, and the start of this trip. */
@Component({
  selector: 'app-trip-preparation',
  imports: [
    ConfirmDialog,
    CountedPipe,
    DriverSelect,
    FormRoot,
    LocalNumberPipe,
    TickAll,
    TranslocoDirective,
    TripTable,
  ],
  templateUrl: './trip-preparation.html',
  styleUrls: ['../../panel.scss', '../../../../shared/ui/lines.scss', './trip-preparation.scss'],
})
export class TripPreparation {
  private readonly dispatchApi = inject(DispatchApi);
  protected readonly page = inject(WorkPage);
  protected readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  readonly destination = input.required<Destination>();
  readonly drivers = input.required<ResourceRef<Driver[] | undefined>>();

  protected readonly specificErrors: SpecificErrors = {
    conflict: 'dispatcher.trips.conflict',
    invalid: 'dispatcher.driver.refused',
  };
  protected readonly selection = new ParcelSelection(
    computed(() => this.destination().parcels),
    true,
  );
  protected readonly weight = computed(() =>
    totalWeight(
      this.destination().parcels.filter(({ trackingNumber }) =>
        this.selection.isTicked(trackingNumber),
      ),
    ),
  );

  private readonly model = signal({ driverId: '' });
  protected readonly tripForm = form(this.model, tripSchema, {
    submission: {
      action: () => this.ask(),
      onInvalid: (field) => field.driverId().focusBoundControl(),
    },
  });
  protected readonly driver = computed(() =>
    valueOf(this.drivers())?.find(({ id }) => id === this.model().driverId),
  );
  protected readonly hasDrivers = computed(() => (valueOf(this.drivers()) ?? []).length > 0);

  /** The trip to confirm. Kept as it is while its dialog is open. */
  protected readonly trip = signal<NewTrip | null>(null);
  protected readonly request = computed(() => this.dispatchApi.startTrip(this.trip()!));

  private async ask(): Promise<void> {
    this.page.clearMessage();
    if (this.selection.check()) {
      this.trip.set({
        destinationCityCode: this.destination().cityCode,
        driverId: this.model().driverId,
        trackingNumbers: this.selection.ticked(),
      });
    }
  }

  protected finish({ destinationCityCode, driver, parcels }: Trip): void {
    this.trip.set(null);
    this.model.set({ driverId: '' });
    this.tripForm().reset();
    this.page.succeed({
      key: 'dispatcher.trips.done',
      params: { city: this.cities.of(destinationCityCode), driver: driver.name },
      parcels: parcels.length,
    });
  }
}
