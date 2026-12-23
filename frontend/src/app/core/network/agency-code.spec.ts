import { toAgencyCode } from './agency-code';

describe('toAgencyCode', () => {
  it.each([
    ['Maârif', 'CAS-MAARIF'],
    ['Guéliz', 'CAS-GUELIZ'],
    ['Aïn Sebaâ', 'CAS-AIN-SEBAA'],
    ['  Hay  Hassani -- 2 ', 'CAS-HAY-HASSANI-2'],
    ["L'Oasis (nord)", 'CAS-L-OASIS-NORD'],
    ['Maârif المعاريف', 'CAS-MAARIF'],
  ])('writes "%s" as %s', (name, code) => {
    expect(toAgencyCode('CAS', name)).toBe(code);
  });

  it('keeps 30 characters at most, without a hyphen at the end', () => {
    expect(toAgencyCode('CAS', 'a'.repeat(100))).toBe(`CAS-${'A'.repeat(26)}`);
    expect(toAgencyCode('CAS', `${'a'.repeat(25)} centre`)).toBe(`CAS-${'A'.repeat(25)}`);
  });

  it.each(['المعاريف', '---', '  '])('has no code for "%s"', (name) => {
    expect(toAgencyCode('CAS', name)).toBeNull();
  });
});
