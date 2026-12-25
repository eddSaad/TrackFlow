import { Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { DriverApi } from '../../../core/deliveries/driver-api';
import { latestValue } from '../../../core/http/latest-value';
import { LanguageService } from '../../../core/i18n/language.service';
import { CityNames } from '../../../core/network/city-names';
import { LocalNumberPipe } from '../../../shared/format/locale-format.pipes';
import { Icon } from '../../../shared/ui/icon/icon';
import { ErrorNotice } from '../../../shared/ui/notice/error-notice';
import { Message } from '../../../shared/ui/success-message/success-message';
import { WorkPage } from '../../../shared/ui/work-page/work-page';
import { BottomAction } from '../bottom-action';
import { LOAD_ERRORS, PARCEL_ERRORS } from '../driver-errors';
import { DELIVERIES_URL } from '../driver-home';
import { LastDelivery } from '../last-delivery';
import { TryBadge } from '../try-badge';
import { DeliveredDialog } from './delivered-dialog';
import { FailedDialog } from './failed-dialog';

/** One parcel at the door of its recipient. */
@Component({
  selector: 'app-parcel',
  imports: [
    BottomAction,
    DeliveredDialog,
    ErrorNotice,
    FailedDialog,
    Icon,
    LocalNumberPipe,
    RouterLink,
    TranslocoDirective,
    TryBadge,
    WorkPage,
  ],
  providers: [CityNames],
  templateUrl: './parcel.html',
  styleUrls: ['../../../shared/ui/lines.scss', './parcel.scss'],
})
export class ParcelPage {
  private readonly driverApi = inject(DriverApi);
  private readonly router = inject(Router);
  private readonly lastDelivery = inject(LastDelivery);
  private readonly cities = inject(CityNames);
  protected readonly language = inject(LanguageService).current;

  /** Bound to the route parameter. */
  readonly trackingNumber = input.required<string>();

  protected readonly listUrl = DELIVERIES_URL;
  protected readonly loadErrors = LOAD_ERRORS;
  protected readonly goneErrors = PARCEL_ERRORS;

  protected readonly lists = rxResource({ stream: () => this.driverApi.deliveries() });
  protected readonly deliveries = latestValue(this.lists);
  /** Undefined when the parcel is not, or no longer, on the vehicle of the driver. */
  protected readonly parcel = computed(() =>
    this.deliveries()?.toDeliver.find((parcel) => parcel.trackingNumber === this.trackingNumber()),
  );

  protected readonly city = computed(() => this.cities.of(this.parcel()?.cityCode ?? ''));
  protected readonly phoneUrl = computed(
    () => `tel:${this.parcel()?.recipient.phone.replace(/[^\d+]/g, '')}`,
  );
  /** Only the place: the name of the recipient must not leave the application. */
  protected readonly mapUrl = computed(() => {
    const place = encodeURIComponent(`${this.parcel()?.streetAddress}, ${this.city()}`);
    return `https://www.google.com/maps/search/?api=1&query=${place}`;
  });

  protected readonly asking = signal<'delivered' | 'failed' | null>(null);

  protected finish(message: Message): void {
    this.lastDelivery.keep(message);
    // The back button must not return to a parcel that is done.
    void this.router.navigateByUrl(DELIVERIES_URL, { replaceUrl: true });
  }

  protected reload(page: WorkPage): void {
    this.asking.set(null);
    page.reload();
  }
}
