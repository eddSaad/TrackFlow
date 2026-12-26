/** Cash paid when the sender takes the parcel back, in MAD. */
export interface Settlement {
  /** A refund is for the sender, a return fee is for the agency. */
  type: 'REFUND' | 'RETURN_FEE';
  amount: number;
}

export type SettlementKind = Settlement['type'] | 'NOTHING';

/** A refund of 0 has its own texts: no money changes hands. */
export function settlementKind({ type, amount }: Settlement): SettlementKind {
  return type === 'REFUND' && amount === 0 ? 'NOTHING' : type;
}
