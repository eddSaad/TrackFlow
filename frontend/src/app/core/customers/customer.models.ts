import { IdType } from '../shipments/shipment.models';

export interface CustomerId {
  idType: IdType;
  idNumber: string;
}

export interface Customer {
  id: string;
  firstName: string;
  lastName: string;
  phone: string;
  email: string | null;
}
