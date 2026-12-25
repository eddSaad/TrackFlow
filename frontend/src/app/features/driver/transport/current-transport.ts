import { inject, Injectable } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { DriverApi } from '../../../core/deliveries/driver-api';
import { latestValue } from '../../../core/http/latest-value';

/** What the driver drives now. Provided by each page. */
@Injectable()
export class CurrentTransport {
  private readonly driverApi = inject(DriverApi);

  readonly request = rxResource({ stream: () => this.driverApi.transport() });
  /** Undefined before the first answer, null when there is no transport. */
  readonly value = latestValue(this.request);
}
