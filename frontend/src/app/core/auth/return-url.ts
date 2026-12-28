import { Role, ROLE_HOME } from './auth.models';

/**
 * Where to go after the login: the page that asked for it, or the home page of the user.
 * The address comes from the URL, so anybody can write it: only the pages of the role are accepted.
 */
export function pageAfterLogin(role: Role, returnUrl = ''): string {
  const home = ROLE_HOME[role];
  const isOwnPage = [`${home}/`, `${home}?`].some((start) => returnUrl.startsWith(start));
  return isOwnPage ? returnUrl : home;
}
