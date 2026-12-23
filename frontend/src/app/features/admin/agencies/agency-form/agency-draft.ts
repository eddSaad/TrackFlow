import { required, SchemaFn, validate } from '@angular/forms/signals';
import { toAgencyCode } from '../../../../core/network/agency-code';
import { Agency, AgencyUpdate } from '../../../../core/network/network.models';
import { matches, requiredText } from '../../../../shared/forms/text-rules';

export interface AgencyDraft {
  regionCode: string;
  cityCode: string;
  name: string;
  address: string;
  phone: string;
}

export function toAgencyDraft(agency: Agency | null): AgencyDraft {
  return {
    regionCode: '',
    cityCode: agency?.cityCode ?? '',
    name: agency?.name ?? '',
    address: agency?.address ?? '',
    phone: agency?.phone ?? '',
  };
}

/** The region, the city and the code never change after the creation. */
export function agencyDraftSchema(adding: () => boolean): SchemaFn<AgencyDraft> {
  return (path) => {
    required(path.regionCode, { when: adding });
    required(path.cityCode, { when: adding });
    requiredText(path.name, 100);
    validate(path.name, ({ value }) =>
      adding() && value().trim() && !toAgencyCode('', value()) ? { kind: 'latinName' } : null,
    );
    requiredText(path.address, 255);
    requiredText(path.phone, 16);
    matches(path.phone, /^\+[1-9][0-9]{7,14}$/, 'internationalPhone');
  };
}

export function toAgencyUpdate({ name, address, phone }: AgencyDraft): AgencyUpdate {
  return { name: name.trim(), address: address.trim(), phone: phone.trim() };
}
