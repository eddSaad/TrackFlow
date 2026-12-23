import { Agency, City, Region } from './network.models';

export const FAKE_REGIONS: Region[] = [
  { code: 'CS', nameFr: 'Casablanca-Settat', nameAr: 'الدار البيضاء-سطات' },
  { code: 'MS', nameFr: 'Marrakech-Safi', nameAr: 'مراكش-آسفي' },
];

export const FAKE_CITIES: City[] = [
  fakeCity('CAS', 'Casablanca', 'الدار البيضاء', 'CS'),
  fakeCity('MAR', 'Marrakech', 'مراكش', 'MS'),
  fakeCity('SAF', 'Safi', 'آسفي', 'MS'),
];

export const GUELIZ = fakeAgency('agency-1', 'MAR', 'Guéliz');
export const MAARIF = fakeAgency('agency-2', 'CAS', 'Maârif');
export const CLOSED_AGENCY = { ...fakeAgency('agency-3', 'MAR', 'Daoudiate'), active: false };

function fakeCity(code: string, nameFr: string, nameAr: string, regionCode: string): City {
  return { code, nameFr, nameAr, regionCode, latitude: 32, longitude: -8 };
}

function fakeAgency(id: string, cityCode: string, name: string): Agency {
  const code = `${cityCode}-${id.toUpperCase()}`;
  return { id, code, name, cityCode, address: '1 rue X', phone: '+212500000001', active: true };
}
