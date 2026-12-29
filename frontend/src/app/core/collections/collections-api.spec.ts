import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom, Observable } from 'rxjs';
import { FAKE_QUOTE } from '../shipments/shipment.testing';
import { AgentCollectionApi } from './agent-collection-api';
import { NewCollection } from './collection.models';
import {
  fakeAgencyCollections,
  fakeCollected,
  fakeCollection,
  fakeDispatchCollections,
  fakeDriverCollections,
} from './collections.testing';
import { DispatchCollectionApi } from './dispatch-collection-api';
import { DriverCollectionApi } from './driver-collection-api';

const BASE = '/v1/api/shipment';
const VISIT = { visitDay: '2026-12-28', halfDay: 'MORNING' } as const;

describe('APIs of the home collections', () => {
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  /** The body that is sent, once the caller has received the answer. */
  async function send<T>(
    call: Observable<T>,
    method: string,
    url: string,
    answer: T,
  ): Promise<unknown> {
    const result = firstValueFrom(call);
    const request = backend.expectOne({ method, url: BASE + url });
    request.flush(answer as object | null);
    expect(await result).toEqual(answer);
    return request.request.body;
  }

  it('serves the agent', async () => {
    const api = TestBed.inject(AgentCollectionApi);
    const created = { requestId: 'request-1', ...VISIT } as NewCollection;

    await send(api.collections(), 'GET', '/agent/collections', fakeAgencyCollections());
    expect(
      await send(api.create(created), 'POST', '/agent/collections', fakeCollection('c1')),
    ).toEqual(created);
    expect(
      await send(
        api.planVisit('c/1', VISIT),
        'PUT',
        '/agent/collections/c%2F1/visit',
        fakeCollection('c1'),
      ),
    ).toEqual(VISIT);
    await send(api.cancel('c1'), 'POST', '/agent/collections/c1/cancel', fakeCollection('c1'));
  });

  it('serves the dispatcher', async () => {
    const api = TestBed.inject(DispatchCollectionApi);
    const given = { driverId: 'moto-1', collectionIds: ['c1'] };
    const received = { driverId: 'moto-1', trackingNumbers: ['TF-1'], cashReceived: 55 };

    await send(api.collections(), 'GET', '/dispatch/collections', fakeDispatchCollections());
    expect(
      await send<unknown>(api.give(given), 'POST', '/dispatch/collections/give', null),
    ).toEqual(given);
    expect(
      await send<unknown>(api.receive(received), 'POST', '/dispatch/collections/receive', null),
    ).toEqual(received);
  });

  it('serves the driver', async () => {
    const api = TestBed.inject(DriverCollectionApi);
    const collect = { idChecked: true, weightKg: 12, cashReceived: 76 } as const;
    const failed = { next: 'TO_CALL_AGAIN', closingReason: null, missedVisits: 1 } as const;

    await send(api.collections(), 'GET', '/driver/collections', fakeDriverCollections());
    expect(
      await send(api.quote('c1', 12), 'POST', '/driver/collections/c1/quote', FAKE_QUOTE),
    ).toEqual({ weightKg: 12 });
    expect(
      await send(
        api.collect('c1', collect),
        'POST',
        '/driver/collections/c1/collect',
        fakeCollected(),
      ),
    ).toEqual(collect);
    expect(
      await send(api.fail('c1', 'NOBODY_HOME'), 'POST', '/driver/collections/c1/failed', failed),
    ).toEqual({ reason: 'NOBODY_HOME' });
  });
});
