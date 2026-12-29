import { computed, Signal } from '@angular/core';
import { Selection } from './selection';

/** The ticked parcels of a list, by tracking number. */
export class ParcelSelection extends Selection {
  constructor(parcels: Signal<readonly { trackingNumber: string }[]>, tickedAtFirst = false) {
    super(
      computed(() => parcels().map(({ trackingNumber }) => trackingNumber)),
      tickedAtFirst,
    );
  }
}
