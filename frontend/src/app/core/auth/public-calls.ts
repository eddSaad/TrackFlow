import { HttpRequest } from '@angular/common/http';
import { CITIES_URL } from '../network/network-api';
import { PUBLIC_SHIPMENT_URL } from '../shipments/public-shipment-api';
import { LOGIN_URL, PASSWORD_CODE_URL, PASSWORD_RESET_URL } from './auth-api';
import { REGISTRATION_URL } from './registration-api';

/** An address that ends with "/" stands for everything under it. */
const PUBLIC_CALLS = [
  { method: 'POST', url: LOGIN_URL },
  { method: 'POST', url: PASSWORD_CODE_URL },
  { method: 'POST', url: PASSWORD_RESET_URL },
  { method: 'POST', url: REGISTRATION_URL },
  { method: 'GET', url: CITIES_URL },
  { method: 'GET', url: PUBLIC_SHIPMENT_URL },
];

/** Works without a session: an old token must not make it fail. */
export function isPublicCall({ method, url }: HttpRequest<unknown>): boolean {
  return PUBLIC_CALLS.some(
    (call) =>
      call.method === method &&
      (call.url.endsWith('/') ? url.startsWith(call.url) : url === call.url),
  );
}
