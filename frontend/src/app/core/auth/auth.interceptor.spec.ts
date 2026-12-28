import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { LOGIN_URL, PASSWORD_CODE_URL, PASSWORD_RESET_URL } from './auth-api';
import { authInterceptor } from './auth.interceptor';
import { fakeToken } from './fake-token.testing';
import { SessionStore } from './session-store';

const PUBLIC_CALLS = [
  ['POST', LOGIN_URL],
  ['POST', PASSWORD_CODE_URL],
  ['POST', PASSWORD_RESET_URL],
  ['POST', '/v1/api/auth/registration/start'],
  ['POST', '/v1/api/auth/registration/complete'],
  ['GET', '/v1/api/network/cities'],
  ['GET', '/v1/api/shipment/public/TF-20261227-4ECD94A2'],
];

describe('authInterceptor', () => {
  const token = fakeToken();
  let http: HttpClient;
  let backend: HttpTestingController;
  let session: SessionStore;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    session = TestBed.inject(SessionStore);
    session.start(token);
  });

  afterEach(() => backend.verify());

  it('adds the token to API calls', () => {
    http.get('/v1/api/shipment').subscribe();

    const { request } = backend.expectOne('/v1/api/shipment');
    expect(request.headers.get('Authorization')).toBe(`Bearer ${token}`);
  });

  it.each([['GET', '/i18n/en.json'], ['GET', 'https://example.com/v1/data'], ...PUBLIC_CALLS])(
    'does not add the token to %s %s',
    (method, url) => {
      http.request(method, url).subscribe();

      expect(backend.expectOne(url).request.headers.has('Authorization')).toBe(false);
    },
  );

  it.each(PUBLIC_CALLS)('keeps the session and the page after a 401 from %s %s', (method, url) => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate');

    http.request(method, url).subscribe({ error: vi.fn() });
    backend.expectOne(url).flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(session.token()).toBe(token);
    expect(navigate).not.toHaveBeenCalled();
  });

  it.each([
    ['GET', '/v1/api/shipment/client/TF-1'],
    ['GET', '/v1/api/shipment/publicity'],
    ['GET', '/v1/api/network/cities/CAS'],
    ['POST', '/v1/api/network/cities'],
    ['DELETE', '/v1/api/shipment/public/TF-1'],
  ])('still adds the token to %s %s', (method, url) => {
    http.request(method, url).subscribe();

    expect(backend.expectOne(url).request.headers.has('Authorization')).toBe(true);
  });

  it('ends the session on a 401 from an API call', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const onError = vi.fn();

    http.get('/v1/api/shipment').subscribe({ error: onError });
    backend.expectOne('/v1/api/shipment').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(session.token()).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login'], {
      queryParams: { sessionEnded: true, returnUrl: '/' },
    });
    expect(onError).toHaveBeenCalledOnce();
  });

  it('goes to the login only once when several calls get a 401', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const urls = ['/v1/api/shipment/client', '/v1/api/tracking/customer'];

    urls.forEach((url) => http.get(url).subscribe({ error: vi.fn() }));
    urls.forEach((url) =>
      backend.expectOne(url).flush(null, { status: 401, statusText: 'Unauthorized' }),
    );

    expect(navigate).toHaveBeenCalledOnce();
  });
});
