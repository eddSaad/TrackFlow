import { Round } from '../../../core/transports/transport.models';
import { totalWeight } from '../total-weight';

export interface RoundTotals {
  toBring: number;
  toPickUp: number;
  weightKg: number;
}

export function totalsOf({ agencies }: Round): RoundTotals {
  const toBring = agencies.flatMap((agency) => agency.toBring);
  const toPickUp = agencies.flatMap((agency) => agency.toPickUp);
  return {
    toBring: toBring.length,
    toPickUp: toPickUp.length,
    weightKg: totalWeight([...toBring, ...toPickUp]),
  };
}
