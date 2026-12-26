import { computed, inject, Signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { SessionStore } from '../../../core/auth/session-store';
import { valueOf } from '../../../core/http/resource';
import { CityNames } from '../../../core/network/city-names';
import { NetworkApi } from '../../../core/network/network-api';

/** Place of the agent, for the titles. Undefined until its name is known: the page works without it. */
export function ownAgency(): Signal<{ name: string; city: string } | undefined> {
  const networkApi = inject(NetworkApi);
  const cities = inject(CityNames);
  const agencyId = inject(SessionStore).agencyId;
  const details = rxResource({
    params: () => agencyId() ?? undefined,
    stream: ({ params }) => networkApi.agency(params),
  });
  return computed(() => {
    const agency = valueOf(details);
    return agency && { name: agency.name, city: cities.of(agency.cityCode) };
  });
}
