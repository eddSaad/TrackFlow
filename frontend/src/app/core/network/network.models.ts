export interface Place {
  code: string;
  nameFr: string;
  nameAr: string;
}

export type Region = Place;

export interface City extends Place {
  regionCode: string;
  latitude: number;
  longitude: number;
}

export interface Agency {
  id: string;
  code: string;
  name: string;
  cityCode: string;
  address: string;
  phone: string;
  active: boolean;
}

export type AgencyUpdate = Pick<Agency, 'name' | 'address' | 'phone'>;
export type NewAgency = Omit<Agency, 'id' | 'active'>;

/** An empty city, or null for active, filters nothing. */
export interface AgencyFilter {
  city: string;
  active: boolean | null;
}
