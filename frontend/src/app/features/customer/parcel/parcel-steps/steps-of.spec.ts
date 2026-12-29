import {
  fakeCustomerShipment as shipment,
  fakeHistory as history,
} from '../../../../core/shipments/customer-shipment.testing';
import { FAKE_QUOTE, REFUND, RETURN_FEE } from '../../../../core/shipments/shipment.testing';
import { bandFact } from '../parcel-band/band-fact';
import { noticeOf } from '../parcel-notice/notice-of';
import { stepsOf } from './steps-of';

const START = ['RECEIVED_AT_AGENCY', 'AT_ORIGIN_WAREHOUSE'] as const;
const TRIP = [...START, 'IN_TRANSIT', 'AT_DESTINATION_WAREHOUSE'] as const;
const OUT = [...TRIP, 'OUT_FOR_DELIVERY'] as const;
const SAME_CITY = { destination: { agencyName: 'Daoudiate', cityCode: 'MAR' } };
const AGENCY = { deliveryMode: 'AGENCY', streetAddress: null } as const;
const LAST_DAY = { lastDayToCollect: '2027-01-10' };

const HOME_WAY = 'received onTheRoad arrived outForDelivery delivered';
const AGENCY_WAY = 'received onTheRoad arrived readyToCollect delivered';

/** The steps with the day of December of each one, and the current one in brackets. */
function read(...[parcel, events]: Parameters<typeof stepsOf>): string {
  return stepsOf(parcel, events)
    .map(({ name, state, at }) => {
      const text = at ? `${name}:${new Date(at).getUTCDate()}` : name;
      return state === 'current' ? `[${text}]` : text;
    })
    .join(' ');
}

// prettier-ignore
describe('steps, notice and main fact of a parcel', () => {
  it.each([
    // home
    [shipment('CREATED'), history('CREATED'), '[collectedAtHome:1] onTheRoad arrived outForDelivery delivered', null, 'expected'],
    [shipment('RECEIVED_AT_AGENCY'), history(START[0]), '[received:1] onTheRoad arrived outForDelivery delivered', null, 'expected'],
    [shipment('AT_ORIGIN_WAREHOUSE'), history(...START), '[received:1] onTheRoad arrived outForDelivery delivered', null, 'expected'],
    [shipment('IN_TRANSIT'), history(...START, 'IN_TRANSIT'), 'received:1 [onTheRoad:3] arrived outForDelivery delivered', null, 'expected'],
    [shipment('AT_DESTINATION_WAREHOUSE'), history(...TRIP), 'received:1 onTheRoad:3 [arrived:4] outForDelivery delivered', null, 'expected'],
    [shipment('OUT_FOR_DELIVERY'), history(...OUT), 'received:1 onTheRoad:3 arrived:4 [outForDelivery:5] delivered', null, 'expected'],
    [shipment('DELIVERED'), history(...OUT, 'DELIVERED'), 'received:1 onTheRoad:3 arrived:4 outForDelivery:5 [delivered:6]', null, 'deliveredOn'],
    // collected at home
    [shipment('AT_ORIGIN_WAREHOUSE'), history('CREATED', 'AT_ORIGIN_WAREHOUSE'), '[collectedAtHome:1] onTheRoad arrived outForDelivery delivered', null, 'expected'],
    [shipment('CANCELED', { settlement: REFUND }), history('CREATED', 'AT_ORIGIN_WAREHOUSE', 'CANCELED'), 'collectedAtHome:1 [canceled:3] atYourAgency', 'comesBackFirst', 'REFUND'],
    [shipment('RETURNING', { settlement: RETURN_FEE }), history('CREATED', ['DELIVERY_FAILED', 'REFUSED'], 'RETURNING'), 'collectedAtHome:1 refused:2 [comingBack:3] atYourAgency', null, 'RETURN_FEE'],
    [shipment('IN_TRANSIT', { price: { ...FAKE_QUOTE.price, homeCollection: 20 } }), [], 'collectedAtHome [onTheRoad] arrived outForDelivery delivered', null, 'expected'],
    // failed deliveries
    [shipment('DELIVERY_FAILED'), history(...OUT, ['DELIVERY_FAILED', 'ABSENT']), 'received:1 onTheRoad:3 arrived:4 [outForDelivery:5] delivered', 'failed', 'newTry'],
    [shipment('AT_DESTINATION_WAREHOUSE'), history(...OUT, ['DELIVERY_FAILED', 'ABSENT'], 'AT_DESTINATION_WAREHOUSE'), 'received:1 onTheRoad:3 [arrived:4] outForDelivery delivered', null, 'expected'],
    [shipment('DELIVERY_FAILED', { goesToAgency: true }), history(...OUT, ['DELIVERY_FAILED', 'ABSENT']), 'received:1 onTheRoad:3 [arrived:4] readyToCollect delivered', 'goesToAgency', 'expected'],
    [shipment('READY_TO_COLLECT', { goesToAgency: true, ...LAST_DAY }), history(...OUT, ['DELIVERY_FAILED', 'ABSENT'], 'AT_DESTINATION_WAREHOUSE', 'READY_TO_COLLECT'), 'received:1 onTheRoad:3 arrived:4 [readyToCollect:8] delivered', 'goesToAgency', 'lastDay'],
    [shipment('DELIVERY_FAILED'), history(...OUT, ['DELIVERY_FAILED', 'REFUSED']), 'received:1 [refused:6] comingBack atYourAgency', 'refused', undefined],
    // agency
    [shipment('AT_DESTINATION_WAREHOUSE', AGENCY), history(...TRIP), 'received:1 onTheRoad:3 [arrived:4] readyToCollect delivered', null, 'expected'],
    [shipment('READY_TO_COLLECT', { ...AGENCY, ...LAST_DAY }), history(...TRIP, 'READY_TO_COLLECT'), 'received:1 onTheRoad:3 arrived:4 [readyToCollect:5] delivered', null, 'lastDay'],
    [shipment('DELIVERED', { ...AGENCY, ...LAST_DAY }), history(...TRIP, 'READY_TO_COLLECT', 'DELIVERED'), 'received:1 onTheRoad:3 arrived:4 readyToCollect:5 [delivered:6]', null, 'deliveredOn'],
    // same city
    [shipment('AT_ORIGIN_WAREHOUSE', SAME_CITY), history(...START), '[received:1] outForDelivery delivered', null, 'expected'],
    [shipment('OUT_FOR_DELIVERY', SAME_CITY), history(...START, 'OUT_FOR_DELIVERY'), 'received:1 [outForDelivery:3] delivered', null, 'expected'],
    [shipment('DELIVERY_FAILED', { ...SAME_CITY, goesToAgency: true }), history(...START, 'OUT_FOR_DELIVERY', ['DELIVERY_FAILED', 'PREFERS_AGENCY']), '[received:1] readyToCollect delivered', 'goesToAgency', 'expected'],
    [shipment('READY_TO_COLLECT', { ...SAME_CITY, ...AGENCY, ...LAST_DAY }), history(...START, 'READY_TO_COLLECT'), 'received:1 [readyToCollect:3] delivered', null, 'lastDay'],
    // returns
    [shipment('RETURNING', { settlement: RETURN_FEE }), history(...OUT, ['DELIVERY_FAILED', 'REFUSED'], 'RETURNING'), 'received:1 refused:6 [comingBack:7] atYourAgency', null, 'RETURN_FEE'],
    [shipment('RETURNED', { settlement: RETURN_FEE }), history(...OUT, ['DELIVERY_FAILED', 'REFUSED'], 'RETURNING', 'RETURNED'), 'received:1 refused:6 comingBack:7 [atYourAgency:8]', 'takeBack', 'RETURN_FEE'],
    [shipment('RETURNING', { ...AGENCY, ...LAST_DAY, settlement: RETURN_FEE }), history(...TRIP, 'READY_TO_COLLECT', 'RETURNING'), 'received:1 notCollected:6 [comingBack:6] atYourAgency', null, 'RETURN_FEE'],
    [shipment('RETURNED', { settlement: RETURN_FEE, givenBackAt: '2026-12-20T10:00:00Z' }), history(...OUT, ['DELIVERY_FAILED', 'REFUSED'], 'RETURNING', 'RETURNED'), 'received:1 refused:6 comingBack:7 [atYourAgency:8]', null, 'takenBackOn'],
    // canceled
    [shipment('CANCELED', { settlement: REFUND }), history(START[0], 'CANCELED'), 'received:1 canceled:2 [atYourAgency]', 'takeBack', 'REFUND'],
    [shipment('CANCELED', { settlement: REFUND }), history(...START, 'CANCELED'), 'received:1 [canceled:3] atYourAgency', 'comesBackFirst', 'REFUND'],
    [shipment('CANCELED', { settlement: REFUND, givenBackAt: '2026-12-20T10:00:00Z' }), history(...START, 'CANCELED'), 'received:1 canceled:3 [atYourAgency]', null, 'takenBackOn'],
    // without the history
    [shipment('OUT_FOR_DELIVERY'), [], 'received onTheRoad arrived [outForDelivery] delivered', null, 'expected'],
    [shipment('DELIVERY_FAILED'), [], 'received onTheRoad arrived [outForDelivery] delivered', 'failed', 'newTry'],
    [shipment('DELIVERED'), [], 'received onTheRoad arrived outForDelivery [delivered]', null, undefined],
    [shipment('RETURNING', { settlement: RETURN_FEE }), [], 'received refused [comingBack] atYourAgency', null, 'RETURN_FEE'],
    [shipment('CANCELED', { settlement: REFUND }), [], 'received [canceled] atYourAgency', null, 'REFUND'],
  ])('$status, case %#', (parcel, events, steps, notice, fact) => {
    expect(read(parcel, events)).toBe(steps);
    expect(noticeOf(parcel, events)).toBe(notice);
    expect(bandFact(parcel, events)?.label).toBe(fact);
  });

  it('has the same way for all the steps of a delivery', () => {
    const names = (...args: Parameters<typeof stepsOf>) =>
      stepsOf(...args)
        .map(({ name }) => name)
        .join(' ');

    expect(names(shipment('IN_TRANSIT'), [])).toBe(HOME_WAY);
    expect(names(shipment('IN_TRANSIT', AGENCY), [])).toBe(AGENCY_WAY);
  });
});
