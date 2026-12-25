import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom, Observable } from 'rxjs';
import { HomesApi } from './homes-api';
import { fakeHome, fakeHomes, fakeReturned, fakeReturns } from './homes.testing';

const HOMES = '/v1/api/shipment/dispatch/homes';
const PARCELS = { driverId: 'moto-1', trackingNumbers: ['TF-1', 'TF-2'] };

describe('HomesApi', () => {
  let api: HomesApi;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(HomesApi);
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
    const request = backend.expectOne({ method, url });
    request.flush(answer as object | null);
    expect(await result).toEqual(answer);
    return request.request.body;
  }

  it('reads the home deliveries', async () => {
    await send(api.homes(), 'GET', HOMES, fakeHomes({ toGive: [fakeHome('TF-1')] }));
  });

  it('gives parcels to a driver', async () => {
    expect(await send<unknown>(api.give(PARCELS), 'POST', `${HOMES}/give`, null)).toEqual(PARCELS);
  });

  it('corrects an address', async () => {
    const call = api.correctAddress('TF/1', '27 rue Neuve');
    expect(await send<unknown>(call, 'PUT', `${HOMES}/TF%2F1/address`, null)).toEqual({
      streetAddress: '27 rue Neuve',
    });
  });

  it('reads the parcels to bring back', async () => {
    await send(api.returns(), 'GET', `${HOMES}/returns`, [fakeReturns([fakeReturned('TF-1')])]);
  });

  it('confirms the parcels that are back', async () => {
    const call = api.confirmReturns(PARCELS);
    expect(await send<unknown>(call, 'POST', `${HOMES}/returns`, null)).toEqual(PARCELS);
  });
});
