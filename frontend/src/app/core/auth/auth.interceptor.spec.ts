import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { LOGIN_URL, PASSWORD_CODE_URL, PASSWORD_RESET_URL } from './auth-api';
import { authInterceptor } from './auth.interceptor';
import { fakeToken } from './fake-token.testing';
import { SessionStore } from './session-store';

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

  it.each([
    LOGIN_URL,
    PASSWORD_CODE_URL,
    PASSWORD_RESET_URL,
    '/i18n/en.json',
    'https://example.com/v1/data',
  ])('does not add the token to %s', (url) => {
    http.get(url).subscribe();

    expect(backend.expectOne(url).request.headers.has('Authorization')).toBe(false);
  });

  it('ends the session on a 401 from an API call', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const onError = vi.fn();

    http.get('/v1/api/shipment').subscribe({ error: onError });
    backend.expectOne('/v1/api/shipment').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(session.token()).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login'], { queryParams: { sessionEnded: true } });
    expect(onError).toHaveBeenCalledOnce();
  });

  it('keeps the session on a 401 from login', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate');

    http.post(LOGIN_URL, {}).subscribe({ error: vi.fn() });
    backend.expectOne(LOGIN_URL).flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(session.token()).toBe(token);
    expect(navigate).not.toHaveBeenCalled();
  });
});
