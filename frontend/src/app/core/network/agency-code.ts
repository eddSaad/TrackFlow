const MAX_LENGTH = 30;

/** Code of a new agency, such as CAS-AIN-SEBAA. Null when the name has no Latin letter or digit. */
export function toAgencyCode(cityCode: string, name: string): string | null {
  const suffix = name
    .normalize('NFD')
    .replace(/\p{Mark}/gu, '')
    .toUpperCase()
    .replace(/[^A-Z0-9]+/g, '-')
    .replace(/^-|-$/g, '');
  // Cutting the code can leave a hyphen at its end.
  return suffix ? `${cityCode}-${suffix}`.slice(0, MAX_LENGTH).replace(/-$/, '') : null;
}
