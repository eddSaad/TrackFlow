export type CashMovementType = 'SHIPMENT_PAID' | 'REFUND' | 'RETURN_FEE';

export interface CashMovement {
  occurredAt: string;
  trackingNumber: string;
  type: CashMovementType;
  agentName: string;
  /** Always positive, in MAD: the type says if it was received or given back. */
  amount: number;
}

/** Cash of one day at the agency, in MAD. The movements are the latest first. */
export interface CashDay {
  date: string;
  movements: CashMovement[];
  received: number;
  givenBack: number;
  total: number;
}
