import { Shipment } from '../../../../core/shipments/shipment.models';

/** Translation key, under "agent.next", of what happens next to the parcel. */
export function nextStepOf(shipment: Shipment): string {
  const { status, deliveryMode, givenBackAt, allowedActions } = shipment;
  if (givenBackAt) {
    return 'givenBack';
  }
  if (allowedActions.includes('GIVE_BACK')) {
    return 'giveBack';
  }
  if (allowedActions.includes('SEND_BACK')) {
    return 'timeOver';
  }
  if (allowedActions.includes('HAND_OVER')) {
    return 'collectHere';
  }
  if (status === 'DELIVERY_FAILED') {
    const refused = shipment.tries.at(-1)?.reason === 'REFUSED';
    return `failed.${refused ? 'backToSender' : (afterFailure(shipment) ?? 'tryAgain')}`;
  }
  if (status === 'AT_DESTINATION_WAREHOUSE' && deliveryMode === 'HOME') {
    return afterFailure(shipment) ?? (shipment.tries.length > 0 ? 'tryAgain' : 'homeDelivery');
  }
  return status;
}

/** What a failure changed for the next step. Null when another try is enough. */
function afterFailure({ goesToAgency, addressToCorrect }: Shipment): string | null {
  if (goesToAgency) {
    return 'homeToAgency';
  }
  return addressToCorrect ? 'addressToCorrect' : null;
}
