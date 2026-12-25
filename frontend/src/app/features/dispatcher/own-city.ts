import { computed, inject, Signal } from '@angular/core';
import { SessionStore } from '../../core/auth/session-store';
import { CityNames } from '../../core/network/city-names';

/** Name of the city of the dispatcher, for the titles. */
export function ownCityName(): Signal<string> {
  const code = inject(SessionStore).cityCode;
  const cities = inject(CityNames);
  return computed(() => cities.of(code() ?? ''));
}
