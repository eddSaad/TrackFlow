import { pageAfterLogin } from './return-url';

describe('pageAfterLogin', () => {
  it.each([
    '/customer/shipments',
    '/customer/shipments/TF-20261227-4ECD94A2',
    '/customer/shipments?group=DELIVERED&page=2',
    '/customer?x=1',
  ])('goes back to %s', (url) => {
    expect(pageAfterLogin('CUSTOMER', url)).toBe(url);
  });

  it.each([
    undefined,
    '',
    '/',
    '/login',
    '/admin',
    '/admin/staff',
    '/customers',
    '//evil.com',
    '//evil.com/customer/',
    'https://evil.com',
    'https://evil.com/customer/shipments',
    '/\\evil.com',
    'javascript:alert(1)',
    'customer/shipments',
  ])('sends a customer who asks "%s" to the home page', (url) => {
    expect(pageAfterLogin('CUSTOMER', url)).toBe('/customer');
  });

  it('gives an agent the pages of the agents only', () => {
    expect(pageAfterLogin('AGENT', '/agent/desk')).toBe('/agent/desk');
    expect(pageAfterLogin('AGENT', '/customer/shipments')).toBe('/agent');
  });
});
