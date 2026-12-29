import { TrackingEvent } from './shipment.models';

/** Translation key of the place of an event. A parcel collected at home starts at the home of its sender. */
export function placeKey({ placeType, newStatus }: Pick<TrackingEvent, 'placeType' | 'newStatus'>) {
  return `places.${placeType === 'HOME' && newStatus === 'CREATED' ? 'SENDER_HOME' : placeType}`;
}
