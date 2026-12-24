import { Agency, City, Region } from '../../../../core/network/network.models';

/** What the form needs to know about the places. */
export interface ShipmentNetwork {
  regions: Region[];
  cities: City[];
  /** Agency of the agent. */
  origin: Agency;
}
