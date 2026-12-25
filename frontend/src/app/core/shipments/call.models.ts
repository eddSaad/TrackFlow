export const CALL_RESULTS = ['ANSWERED', 'NO_ANSWER', 'WRONG_NUMBER'] as const;
export type CallResult = (typeof CALL_RESULTS)[number];

export interface NewCall {
  result: CallResult;
  note: string | null;
}

export interface Call extends NewCall {
  agentName: string;
  calledAt: string;
}
