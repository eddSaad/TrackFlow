import { inject, ResourceRef, Signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { forkJoin } from 'rxjs';
import { SessionStore } from '../../../core/auth/session-store';
import { NetworkApi } from '../../../core/network/network-api';
import { Agency, City, Region } from '../../../core/network/network.models';

/** What a form of the agent needs to know about the places. */
export interface AgentNetwork {
  regions: Region[];
  cities: City[];
  /** Agency of the agent. */
  origin: Agency;
}

export function agentNetwork(): ResourceRef<AgentNetwork | undefined> {
  const networkApi = inject(NetworkApi);
  const agencyId = inject(SessionStore).agencyId;
  return rxResource({
    params: () => agencyId() ?? undefined,
    stream: ({ params }) =>
      forkJoin({
        regions: networkApi.regions(),
        cities: networkApi.cities(),
        origin: networkApi.agency(params),
      }),
  });
}

/** Active agencies of the chosen city. The code is empty before the choice. */
export function agenciesOf(cityCode: Signal<string>): ResourceRef<Agency[] | undefined> {
  const networkApi = inject(NetworkApi);
  return rxResource({
    params: () => cityCode() || undefined,
    stream: ({ params }) => networkApi.activeAgencies(params),
  });
}
