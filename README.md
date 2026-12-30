# TrackFlow

[![CI](https://github.com/eddSaad/TrackFlow/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/eddSaad/TrackFlow/actions/workflows/ci.yml)

Shipment tracking platform for a fictional logistics company. Agents register shipments, customers follow their own parcels, and every status change is recorded as an event and turned into a tracking timeline.

The backend is split into independent Spring Boot microservices behind an API gateway. Services communicate through Kafka events and direct REST calls.

## Architecture

```
                         ┌──────────────┐
   client ──────────────▶│   gateway    │  JWT validation, CORS, circuit breakers, correlation ID
                         └──────┬───────┘
          ┌─────────────────────┼──────────────────────┐
          ▼                     ▼                      ▼
   ┌─────────────┐      ┌──────────────┐       ┌──────────────┐
   │  identity   │◀─────│   shipment   │       │   tracking   │
   │  (Oracle)   │ REST │   (Oracle)   │       │  (MongoDB)   │
   └──────┬──────┘      └──────┬───────┘       └──────▲───────┘
          │ REST (service JWT) │ Kafka                  │ Kafka
          ▼                    ▼                        │
   ┌──────────────┐     shipment.created ───────────────┤
   │ notification │◀─── shipment.status-changed ────────┘
   │ (SMTP email) │     shipment.cash ──────────▶ ┌──────────────┐
   └──────────────┘                               │   payment    │◀── gateway
                                                  │   (Oracle)   │
                                                  └──────────────┘
```

Who asks what to whom, with REST:

| Service | Asks | For |
|---|---|---|
| `identity` | `network` | the place of work of an employee |
| `identity` | `notification` | the emails with a code and the invitations |
| `shipment` | `network` | the agencies, the distance, the names of the cities |
| `shipment` | `identity` | the sender: names, phone, email |
| `notification` | `shipment` | what an email about a shipment needs |

| Service | Port | Role | Storage |
|---|---|---|---|
| `gateway` | 8083 | Single entry point: JWT validation, routing, circuit breakers, CORS, correlation ID | none |
| `identity` | 8081 | Users, customers, registration, login, JWT issuance | Oracle |
| `shipment` | 8085 | Shipment lifecycle, status history, event publishing | Oracle |
| `tracking` | 8082 | Consumes shipment events, serves the tracking timeline | MongoDB |
| `notification` | 8084 | Sends the emails: codes and invitations for `identity`, and the steps of a shipment from its events | none |
| `network` | 8086 | Regions, cities, warehouses, agencies, estimated distance between cities | Oracle (own `NETWORK` schema) |
| `payment` | 8087 | Keeps every amount received or given back at the agencies, serves the cash of the day and of a period | Oracle (own `PAYMENT` schema) |
| `discovery` | 8761 | Eureka server | none |

Infrastructure for local development (`docker-compose.yaml`): Oracle Free, Kafka (KRaft, single node), MongoDB 7, Mailpit (local SMTP, web UI on port 8025).

## Features

**Shipments** (`shipment`)
- An agent searches the customer by ID type (`CIN` / `PASSPORT`) and ID number, asks for a price, then creates the shipment. The origin is always the agency of the agent (`agencyId` claim).
- The server sets the price, the date, the origin and the status. They are never read from the request.
- `shipment` first checks both agencies and gets the distance from `network`, then finds or creates the sender in `identity`. A refused shipment never creates a customer. Each of these two steps is tried again twice when the service answers 503.
- The names of the agencies and the sender are copied in the shipment, so reading a shipment needs no other service.
- Each creation has a `requestId` chosen by the client. The same request sent again, even at the same moment, returns the first shipment (HTTP 200 instead of 201).
- Unique tracking number in the format `TF-<yyyyMMdd>-<8 hex characters>`. When a number is already used, the creation tries a new one, 3 tries at most.
- Price in MAD (`shipment.pricing.*` in `application.properties`):

  | Part | Amount |
  |---|---|
  | Base, first 5 kg included | 25 |
  | Distance | 10 per 300 km started, 0 for 0 km |
  | Extra weight | 3 per kg started above 5 kg |
  | Home delivery | 20 |
  | Collection at the home of the sender | 20, or 0 for a parcel brought to the agency |

  Example: 12 kg from Marrakech to Casablanca (285 km), delivered at home: 25 + 10 + 21 + 20 = 76 MAD. Collected at home too: 96 MAD. `collectedAtHome` in the quote gives this price.
- Without payment, a parcel is not accepted: see "Cash" below.
- Expected delivery date (`shipment.delivery.*`): 1 day of preparation, 1 day per 400 km started and 1 day for a home delivery. Sundays do not count. After 17:00 (Africa/Casablanca) or on a Sunday, the reception counts from the next day that is not a Sunday.
- Status lifecycle enforced in the domain model; an invalid transition returns HTTP 409.

  ```
  CREATED (collected at home) → AT_ORIGIN_WAREHOUSE
  RECEIVED_AT_AGENCY       → AT_ORIGIN_WAREHOUSE, CANCELED
  AT_ORIGIN_WAREHOUSE      → IN_TRANSIT, OUT_FOR_DELIVERY, READY_TO_COLLECT, CANCELED
  IN_TRANSIT               → AT_DESTINATION_WAREHOUSE
  AT_DESTINATION_WAREHOUSE → OUT_FOR_DELIVERY, READY_TO_COLLECT, RETURNING
  OUT_FOR_DELIVERY         → DELIVERED, DELIVERY_FAILED
  DELIVERY_FAILED          → AT_DESTINATION_WAREHOUSE, RETURNING
  READY_TO_COLLECT         → DELIVERED, RETURNING
  RETURNING                → RETURNED
  ```
- `allowedActions` in the response tells what the agent can do now: `CANCEL`, `HAND_OVER`, `SEND_BACK`, `GIVE_BACK`, `ADD_CALL`. Only the agents of the origin agency can cancel, and never while the parcel is on the road.
- Every transition is stored in a status history table, with the type of place (`AGENCY`, `WAREHOUSE`, `ROAD`, `HOME`), the name of the agency, the city, the employee and the reason of a failed home delivery. `HOME` is the address of the sender for `CREATED`, of the recipient for the other statuses. For `ROAD`, the city is the destination of the trip, or the city of the home delivery. Optimistic locking (`@Version`) on the shipment.
- Customers can only read their own shipments (the shipment is looked up by tracking number **and** the `customerId` claim of the JWT).

**Path of a parcel** (`shipment`)

```
agency ──van──▶ warehouse ──intercity trip──▶ warehouse ──van──▶ agency ──▶ recipient
        round    (city A)                      (city B)   round
```

- A parcel has a status and a location: `AGENCY`, `WAREHOUSE`, `ON_ROAD` or `HOME` (delivered at the address of the recipient), with a city. In the same city there is no trip.
- The next step comes from the status, the location, the delivery mode, the origin and the destination:

  | Where | Parcel | Next step |
  |---|---|---|
  | Agency | received, or returning from the destination agency | `TO_WAREHOUSE`: give it to the next round |
  | Warehouse of another city | all | `TRIP` |
  | Warehouse of the right city | home delivery that does not go back and does not go to the agency | `HOME_DELIVERY` |
  | Warehouse of the right city | all the others | `ROUND` to the agency |
  | Destination agency | `READY_TO_COLLECT` | `COLLECT` |
  | Origin agency | `RETURNED` or `CANCELED` | `GIVE_BACK` to the sender |

  A `RETURNING` or `CANCELED` parcel goes to its origin agency, the others to their destination agency.
- **Round**: a `VAN` driver takes the parcels of the warehouse to the agencies of the city, and brings back those that the agencies give him. The planned times are 12:00 and 17:00, not on Sunday, but a round can start at any time. One round per city, day and time.
- **Trip**: an `INTERCITY` driver takes the chosen parcels to the warehouse of another city.
- A driver has one transport on the road at most. He must be active, in the city of the dispatcher and of the right type: `shipment` asks `identity` before it saves anything (503 when `identity` is down).
- **Arrival**: the dispatcher confirms the parcels that he sees. The others are missing, with the name of the driver, and can be confirmed later. A parcel that the driver could not leave at an agency is confirmed at the warehouse again.
- **Agency desk**: the agent gives the parcels to send, confirms the parcels that arrive, hands them over, and notes his calls to the recipient. The recipient has 15 days to collect the parcel; after the last day it can be sent back to its origin agency, then to the sender. In these lists, each parcel has its target agency, its delivery mode and the person to see: the recipient when he collects the parcel, else the sender.
- For the rounds and the trips, the dispatcher sees the target agency and the delivery mode, never the name or the phone of a customer.
- A request with several parcels is all or nothing: when one parcel is not in the right place anymore, the answer is 409 with its number in `trackingNumbers`, and nothing changes. When two people act on the same parcel at the same moment, one succeeds and the other gets 409.
- Settings in `shipment/src/main/resources/application.properties`:

  | Property | Value | Meaning |
  |---|---|---|
  | `shipment.rounds.planned-times` | `12:00,17:00` | Planned rounds of each city, except on Sunday |
  | `shipment.delivery.days-to-collect` | `15` | Days to collect a parcel at the agency |
  | `shipment.delivery.time-zone` | `Africa/Casablanca` | Time zone of the days, rounds and dates |

**Home delivery** (`shipment`)

```
warehouse ──given──▶ driver takes it ──▶ delivered to the recipient or to another person
    ▲                      │
    └── confirmed back ◀── failed ──▶ tried again, agency, or sender
```

- One home delivery is one try. A parcel has one open try at most: the database refuses a second one.
- The dispatcher gives the parcels to a `MOTORBIKE` or `VAN` driver of the city, and can change the driver until the parcel is taken. The status changes only when the driver takes the parcel (`OUT_FOR_DELIVERY`). The agent can cancel until then.
- After a failure (`DELIVERY_FAILED`), the driver keeps the parcel until the dispatcher confirms it at the warehouse. The reason decides what happens next:

  | Reason | Counts as a try | Next |
  |---|---|---|
  | `ABSENT`, `NO_PHONE_ANSWER` | yes | `TRY_AGAIN`, or `AGENCY` after the 3rd failed try |
  | `WRONG_ADDRESS` | yes | the same, but the dispatcher must correct the address before the next try |
  | `PREFERS_AGENCY` | no | `AGENCY` |
  | `REFUSED` | no | `SENDER` (`RETURNING`) |
  | `NOT_ATTEMPTED` | no | `TRY_AGAIN` |

  A parcel that goes to the agency takes a round and waits there like an agency delivery. Its delivery mode and its price do not change.
- The driver sees the street before he takes the parcel, the name and the phone of the recipient while he delivers it, and nothing personal afterwards.
- The agent sees the tries of a shipment: driver, times, result, reason and who received the parcel. The customer sees the reasons in the tracking, but neither the employees nor who received the parcel.
- Settings:

  | Property | Value | Meaning |
  |---|---|---|
  | `shipment.homes.max-tries` | `3` | Failed tries before the parcel goes to the agency |
  | `shipment.homes.max-weight-kg.motorbike` | `20` | Maximum weight of a parcel for a motorbike |
  | `shipment.homes.max-weight-kg.van` | `100` | Maximum weight of a parcel for a van |

**Collection at home** (`shipment`)

```
agent records ──▶ dispatcher gives ──▶ driver at the door ──▶ shipment CREATED ──▶ warehouse
     ▲                                        │                              (parcel and cash together)
     └──────── new visit ◀── missed ──────────┘
```

- A sender phones an agency: the agent records a collection request with a day and a half-day. There is no shipment yet, and nothing is paid. The customer is found or created in `identity` after all the other checks.
- The dispatcher gives the visits to a `MOTORBIKE` or `VAN` driver of the city, and can change the driver until the parcel is collected. A parcel of more than 20 kg, as said by the sender, is never for a motorbike.
- At the door, the driver checks the ID card, weighs the parcel, says the price and takes the cash. Only then the shipment is created, with the status `CREATED`, in one transaction with its history, its two events and the request. The id of the request is the `requestId` of the shipment: a driver who taps twice gets the first shipment.
- The origin is the agency that took the call. A `CREATED` parcel is on the road in its city and cannot be canceled.
- At the warehouse, the dispatcher confirms the parcels and the exact total of their cash together. The other parcels stay in the name of the driver. Then the usual rules apply.
- States of a request:

  | State | Meaning |
  |---|---|
  | `PLANNED` | With or without a driver |
  | `TO_CALL_AGAIN` | A visit was missed: the agent calls the sender and plans a new one, without a driver |
  | `COLLECTED` | The shipment exists |
  | `CLOSED` | `CANCELED_BY_SENDER`, `NOT_HOME`, `SENDER_REFUSED` or `ID_MISMATCH` |

- When a visit fails, its reason decides what happens next:

  | Reason | Missed visit | Next |
  |---|---|---|
  | `NOBODY_HOME`, `NO_ANSWER` | yes | `TO_CALL_AGAIN`, or `CLOSED` with `NOT_HOME` at the last visit |
  | `TOO_HEAVY` | no | `PLANNED` without a driver, for a van only. Only a motorbike can say it |
  | `SENDER_REFUSES` | no | `CLOSED` with `SENDER_REFUSED` |
  | `ID_MISMATCH` | no | `CLOSED` with `ID_MISMATCH` |

- A visit day is refused on a Sunday, in the past, too far away, or today when the half-day is over. The dispatcher sees the visits that are `late`.
- The ID number is only shown to the driver of a planned visit: never to an agent or a dispatcher, in an event or in a log.
- Settings (the maximum weight for each type of driver is the one of the home deliveries):

  | Property | Value | Meaning |
  |---|---|---|
  | `shipment.collections.max-visits` | `2` | Missed visits before the request is closed |
  | `shipment.collections.max-days-ahead` | `7` | Last day that can be chosen for a visit |
  | `shipment.collections.morning.start`, `.end` | `09:00`, `13:00` | `MORNING` |
  | `shipment.collections.afternoon.start`, `.end` | `14:00`, `18:00` | `AFTERNOON` |

**Cash** (`shipment` → Kafka → `payment`)
- `shipment` decides every amount, in MAD with 2 decimals:

  | Type | Amount | When the cash moves |
  |---|---|---|
  | `SHIPMENT_PAID` | total price | at the creation |
  | `COLLECTED_AT_HOME` | total price | when the driver collects the parcel at home |
  | `REFUND` | canceled at the agency: total price. Canceled at the origin warehouse: total price minus the home collection and minus 20, never below 0 | when the parcel is given back to the sender |
  | `RETURN_FEE` | base and distance of the saved price, without the extra weight, the home delivery and the home collection | when the parcel is given back to the sender |

- The agent sends the amount that he saw: `cashReceived` at the creation, `refund` for a cancel, `amount` to give back. When it is not the right one, the answer is 409 with `message` and `expectedAmount`, and nothing is saved: at the creation, not even the customer. A parcel that reached the warehouse meanwhile is an example.
- The refund is saved in the shipment at the cancel, so new rates never change it.
- In the answers for the agent, `cancelRefund` is what the sender would get back now (null when `CANCEL` is not allowed), and `settlement` (`type`, `amount`) is what is paid when the parcel is given back, for `CANCELED`, `RETURNING` and `RETURNED`.
- One event for each amount, in the outbox with the change of the shipment. A refund of 0 has no event. `shipment` never calls `payment`: when `payment` is stopped the agencies still work, and the movements arrive when it starts again.
- `payment` saves one movement for each event, with the id of the event: a duplicate is ignored. A movement is never updated or deleted. An invalid event goes to `shipment.cash.DLT` at once. When the database is unavailable, the event waits: a new try every 5 seconds, without limit, and never the dead-letter topic. After any other failure there are 3 more tries, 1 second apart, before the dead-letter topic.
- The cash of the day is always the one of the agency of the JWT: `total` = `received` (`SHIPMENT_PAID` and `RETURN_FEE`) - `givenBack` (`REFUND`). The amounts are positive, the type gives the direction. `COLLECTED_AT_HOME` is saved with the origin agency and the driver, but it is never in the cash of the day: the driver brings it to the warehouse.
- **Deploy `payment` before `shipment`**: an old `payment` does not know `COLLECTED_AT_HOME` and would send these events to the dead-letter topic.
- Settings:

  | Property | Value | Meaning |
  |---|---|---|
  | `shipment.pricing.home-collection` | `20` | Price of a collection at home |
  | `shipment.pricing.warehouse-cancel-fee` | `20` | Kept from the refund of a parcel canceled at the origin warehouse |
  | `payment.time-zone` | `Africa/Casablanca` | Time zone of the cash days |

**Statistics for the admin** (`shipment` and `payment`)
- Each service gives the numbers of a period from its own data only, never those of the other one. The client joins the two answers: the parcels are per city, the cash is per agency.
- `from` and `to` are required and both included. A day starts and ends at midnight in Morocco. The answer is 400 when `from` is after `to`, when `to` is in the future, or for more than 31 days.
- Parcels (`shipment`): the `total`, one line for each day, also without a new parcel, and one line for each city with at least one number:

  | Number | Rule |
  |---|---|
  | `newParcels` | Shipments created in the period, in the city of their origin agency. A canceled parcel counts, because the company received it |
  | `delivered` | Parcels delivered in the period, at home or at the agency, in the city of their destination agency |
  | `homeTries` | Home delivery tries finished in the period, in the city of the try, without `NOT_ATTEMPTED` because the driver never went there |
  | `homeDeliveries` | The tries of `homeTries` that ended with a delivery. The client calculates the percentage |
  | `averageDeliveryHours` | From the creation to the delivery of the parcels of `delivered`, with one decimal, null when there is none. The total comes from all the parcels, not from the averages of the cities |

  A collection request is not a parcel until the driver collects it.
- Cash (`payment`): `received`, `givenBack` and `total`, for all the agencies and for each agency with a movement. All the types count, also `COLLECTED_AT_HOME`, so an agency can have more here than in its cash of the day.
- No name, phone, tracking number or employee in these answers.

**Screens** (`frontend`, in English, French and Arabic)
- Agent, "My agency" (`/agent/desk`): parcels to send, arriving, ready to collect and to give back. On the page of a shipment: hand over, send back, give back, cancel, the calls to the recipient, the tries of a home delivery, and what happens next to the parcel. The agent confirms the cash at the creation, and sees what to give or take before a cancel or a return. "Home collections" (`/agent/collections`): the visits that are planned, the senders to call again and what finished today; the page of a new request (`/agent/collections/new`) shows what to tell the sender, with the lowest price. "Cash of the day" (`/agent/cash`): the movements of a day and what must be in the cash box.
- Dispatcher (`/dispatcher`): agency rounds, with extra rounds at any time; receive parcels, by scanning or ticking them, also the failed deliveries that each driver brings back; evening trips; home deliveries (`/dispatcher/homes`): give the parcels to a motorbike or van driver, the late ones first, change the driver until the parcel is taken, and correct a wrong address; home collections (`/dispatcher/collections`): give the visits to the drivers, then receive the parcels and count the cash of each driver.
- Driver (`/driver`), made for a phone. What they see depends on their type: a motorbike has the home deliveries and the home collections, a van also has its round, an intercity driver has only the trip. They tick the parcels that they take, then open each one to call, see the map, and save the delivery or the reason of the failure. For a home collection (`/driver/collections`), they compare the ID card, type the weight, take the cash of the price that the server gives, and write the tracking number on the parcel. The round and the trip are to read only: the agencies and the dispatchers confirm the parcels.
- Admin (`/admin`): statistics, the first page (`/admin/statistics`): new parcels, deliveries, success of the home deliveries and cash of the last 7 or 30 days, with a chart of the new parcels per day and a table by city; the agencies (`/admin/agencies`); the staff (`/admin/staff`).
- When a parcel is refused (409), the page names it and offers to reload the list. Nothing was saved.
- The routes are in `frontend/README.md`.

**Customers** (`shipment`, `tracking`)
- `GET /v1/api/shipment/client` gives the shipments of the logged in customer, latest first, with `counts` for each group and `toTakeBack`: the parcels that wait at the origin agency, with the refund or the return fee. Groups: `ALL`, `ON_THE_WAY`, `DELIVERED`, `RETURNED_OR_CANCELED`.
- The public page needs only a tracking number, and gives 5 values: number, status, both city codes and the expected date (null when the parcel is delivered, goes back or is canceled). Small letters and spaces around the number are accepted. An unknown number and a wrong format give the same 404.
- After a failed home delivery, the expected date is the next working day, except when the recipient refused the parcel.

**Emails about the shipments** (`notification`)
- To the recipient: `IN_TRANSIT`, `OUT_FOR_DELIVERY` (at each try), `READY_TO_COLLECT`. To the sender: `DELIVERED`, `RETURNING`, `RETURNED`, `CANCELED`. The other statuses send nothing.
- `notification` reads `shipment.status-changed` with the group `notification`, then asks `shipment` for the names, addresses and amounts: they are never in the events.
- No email when the event is too old, when the shipment changed since, when the parcel was given back, or when there is no address.
- One HTML template (`templates/shipment-email.html`) and a plain text version, French then Arabic. The texts are in `messages/shipment-emails*.properties`.
- `shipment`, `network` or the mail server is unavailable: the event waits and is tried again until it is too old. An invalid event, an unknown shipment and a refused address go at once to `shipment.status-changed.notification.DLT`, the other errors after 3 new tries.
- The events wait one behind the other: a mail server that is down delays all the emails, in order.
- An email can be sent twice when the service stops just after sending it.

  | Property | Value | Meaning |
  |---|---|---|
  | `notification.shipment-emails.max-age` | `24h` | An older event sends no email |
  | `notification.shipment-emails.retry-interval` | `10s` | Between two tries while another server is unavailable |
  | `notification.shipment-emails.time-zone` | `Africa/Casablanca` | Time zone of the dates in the emails |
  | `front.url` | `FRONT_URL`, or `http://localhost:4200` | Start of the links: `/track/{trackingNumber}` for the recipient, `/customer/shipments/{trackingNumber}` for the sender |

**Events** (`shipment` → Kafka → `tracking`, `payment` and `notification`)
- Topics: `shipment.created`, `shipment.status-changed` and `shipment.cash` (read by `payment`), keyed by tracking number (ordering per shipment).
- Transactional outbox: the event is saved in the same transaction as the shipment, then a relay sends it to Kafka every 2 seconds. Producer: `acks=all`, idempotence enabled.
- An event is sent only when the status changes, not for a change of location.
- The events of `tracking` carry the status, the type and name of the place, the city code, the name of the employee and the reason of a failed home delivery. They never contain the recipient, a phone, an email or an address.
- `tracking` stores one `TrackingEvent` document per event, using the `eventId` as the document id. A replayed event raises a duplicate-key error and is ignored.
- Failed consumption: retried 3 times with a 1 second back-off, then sent to the dead-letter topics `shipment.created.DLT` and `shipment.status-changed.DLT` (`tracking`; `notification` has its own, see above).
- Timeline endpoints return events ordered by time; customers only see the timeline of their own shipments, with the name of the agency but never the name of the employee.

**Identity** (`identity`)
- Roles:

  | Role | Works in | JWT claims, besides `sub`, `roles`, `name` and `userId` |
  |---|---|---|
  | `ADMIN` | everywhere | |
  | `AGENT` | one agency | `agencyId`, `cityCode` (city of the agency) |
  | `DISPATCHER` | one city | `cityCode` |
  | `DELIVERY_PERSON` | one city, with a `driverType`: `MOTORBIKE`, `VAN` or `INTERCITY` | `cityCode`, `driverType` |
  | `CUSTOMER` | | `customerId` |
  | `SERVICE` | calls between services only | |
- Customers are identified by ID type and ID number, trimmed and in capitals. When the ID is known, `find-or-create` needs the same names (capitals, accents and extra spaces are ignored), else 409; then it saves the new phone, and the new email if one is given. The login email never changes.
- Login with email and password, for accounts that are enabled **and** activated. Emails are trimmed and saved in lower case.
- Staff accounts are created by an admin, without password. The agency or city is checked in `network`: when it is down, the answer is 503 and nothing is saved. The employee receives an invitation by email, then chooses a password with a code.
- Password by email, for staff activation and forgotten passwords: 6-digit code valid 5 minutes and usable once, ended by 5 wrong tries. At most one code per minute and 5 per hour for each account. The answers never reveal whether an account exists.
- Account claim flow for customers created by an agent: find the customer by ID → confirm the masked email → receive a 6-digit code → set a password.
  - Registration session valid 15 minutes; code valid 5 minutes.
  - 5 wrong codes or 5 wrong emails end the session. New code after 60 seconds, 3 codes per session and 5 sessions per hour at most, else HTTP 429.
  - A customer without email cannot activate an account online: `customerFound` is true, without session.
  - The code is generated with `SecureRandom` and stored hashed (BCrypt).
  - Delivery goes through `notification` by email only.

**Network** (`network`)
- 12 regions, 36 cities and 41 agencies, inserted from `network/src/main/resources/data/network.json` when the database is empty.
- Each city has exactly one warehouse, created with the city.
- Agencies are deactivated, never deleted: an inactive agency leaves the normal list but can still be read by id.
- Distance: straight line × 1.3, rounded to the nearest km.

**Gateway** (`gateway`)
- Routes: `/v1/api/auth/**`, `/v1/api/staff/**` and `/v1/api/customer/**` → identity, `/v1/api/shipment/**` → shipment, `/v1/api/tracking/**` → tracking, `/v1/api/network/**` → network, `/v1/api/payment/**` → payment.
- Resilience4j circuit breaker on the shipment, tracking, network and payment routes (10-call window, 5 minimum calls, 50 % failure threshold, 10 s open state). When open, a fallback returns HTTP 503 with a JSON message.
- Timeouts: 2 s connect, 10 s read.
- `X-Correlation-ID` filter: validates or generates the ID, puts it in the logging context, returns it in the response and forwards it downstream.
- CORS with configurable origins (`cors.allowed-origins`).
- Actuator: `health` is public, other actuator endpoints require `ADMIN`.

## API

All paths below are called through the gateway.

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/v1/api/auth/login` | public | Returns a Bearer JWT |
| POST | `/v1/api/auth/password/code` | public | Ask for a password code by email; always 204 |
| POST | `/v1/api/auth/password/reset` | public | Set the password with the code, and activate the account |
| GET | `/v1/api/staff` | `ADMIN` | Staff list; filters `role`, `agencyId`, `cityCode`, `active`; `page` and `size` (20 by default, 100 at most) |
| GET | `/v1/api/staff/drivers?type={VAN, MOTORBIKE or INTERCITY}` | `DISPATCHER` | Active drivers of the city of the dispatcher; `type` is optional |
| GET | `/v1/api/staff/{id}` | `ADMIN` | One staff member |
| POST | `/v1/api/staff` | `ADMIN` | Create an `AGENT` (`agencyId`), a `DISPATCHER` (`cityCode`) or a `DELIVERY_PERSON` (`cityCode`, `driverType`) |
| PUT | `/v1/api/staff/{id}` | `ADMIN` | Change the names, phone, agency or city, and driver type |
| PATCH | `/v1/api/staff/{id}/active` | `ADMIN` | Activate or deactivate; not yourself |
| POST | `/v1/api/staff/{id}/invitation` | `ADMIN` | Send the invitation again, before the activation |
| POST | `/v1/api/auth/registration/start` | public | Start the account claim flow with ID type and number |
| POST | `/v1/api/auth/registration/verify-contact` | public | Confirm the email, sends a code |
| POST | `/v1/api/auth/registration/verify-code` | public | Check the 6-digit code |
| POST | `/v1/api/auth/registration/resend-code` | public | Send a new code |
| POST | `/v1/api/auth/registration/complete` | public | Create the user account |
| POST | `/v1/api/customer/search` | `AGENT` | Find a customer by ID; 404 when unknown |
| POST | `/v1/api/customer/find-or-create` | `AGENT` | Find or create a customer by ID; 409 when the ID belongs to another name |
| POST | `/v1/api/shipment/agent/quote` | `AGENT` | Distance, price and expected delivery date; `collectedAtHome` is optional; saves nothing |
| POST | `/v1/api/shipment/agent` | `AGENT` | Create a shipment, with `cashReceived` equal to the total price; the same `requestId` returns the first one |
| GET | `/v1/api/shipment/agent/{trackingNumber}` | `AGENT` | Read any shipment, with the `allowedActions` of the agent, `cancelRefund`, `settlement`, the `tries` of a home delivery, `addressToCorrect` and `goesToAgency` |
| POST | `/v1/api/shipment/agent/{trackingNumber}/cancel` | `AGENT` of the origin agency | Cancel a shipment before it leaves the origin warehouse: `refund`; 409 while it is on the road |
| POST | `/v1/api/shipment/agent/{trackingNumber}/hand-over` | `AGENT` of the agency of the parcel | The recipient collects the parcel |
| POST | `/v1/api/shipment/agent/{trackingNumber}/send-back` | `AGENT` of the agency of the parcel | Send it back, after the last day to collect it |
| POST | `/v1/api/shipment/agent/{trackingNumber}/give-back` | `AGENT` of the origin agency | Give a returned or canceled parcel to the sender: `amount` of the refund or of the return fee |
| GET | `/v1/api/shipment/agent/{trackingNumber}/calls` | `AGENT` | Calls to the recipient |
| POST | `/v1/api/shipment/agent/{trackingNumber}/calls` | `AGENT` of the agency of the parcel | Add a call: `result` (`ANSWERED`, `NO_ANSWER`, `WRONG_NUMBER`) and an optional `note` |
| GET | `/v1/api/shipment/agent/desk` | `AGENT` | Parcels to send, arriving, ready and to give back (with their `settlement`), and the rounds on the road |
| POST | `/v1/api/shipment/agent/desk/give` | `AGENT` | Give parcels to a round: `roundId`, `trackingNumbers` |
| POST | `/v1/api/shipment/agent/desk/receive` | `AGENT` | Confirm parcels that arrive: `trackingNumbers` |
| POST | `/v1/api/shipment/agent/collections` | `AGENT` | Record a collection at home; the same `requestId` returns the first one |
| GET | `/v1/api/shipment/agent/collections` | `AGENT` | Requests of the agency: `planned`, `toCallAgain`, `finishedToday` |
| PUT | `/v1/api/shipment/agent/collections/{id}/visit` | `AGENT` of the agency of the request | Plan a new visit after a missed one: `visitDay`, `halfDay` (`MORNING` or `AFTERNOON`) |
| POST | `/v1/api/shipment/agent/collections/{id}/cancel` | `AGENT` of the agency of the request | Cancel a request until the parcel is collected |
| GET | `/v1/api/shipment/dispatch/rounds` | `DISPATCHER` | Rounds of today, started or to prepare |
| POST | `/v1/api/shipment/dispatch/rounds` | `DISPATCHER` | Start a round: `time` (`HH:mm`), `driverId` |
| GET | `/v1/api/shipment/dispatch/trips` | `DISPATCHER` | Parcels waiting for a trip, per city, and the trips of today |
| POST | `/v1/api/shipment/dispatch/trips` | `DISPATCHER` | Start a trip: `destinationCityCode`, `driverId`, `trackingNumbers` |
| GET | `/v1/api/shipment/dispatch/arrivals` | `DISPATCHER` | Transports to confirm at the warehouse |
| POST | `/v1/api/shipment/dispatch/arrivals/{transportId}` | `DISPATCHER` | Confirm `trackingNumbers`; the transport is back |
| GET | `/v1/api/shipment/dispatch/homes` | `DISPATCHER` | Home deliveries of the city: `toGive`, `given`, `out` |
| POST | `/v1/api/shipment/dispatch/homes/give` | `DISPATCHER` | Give parcels to a driver, or change their driver: `driverId`, `trackingNumbers` |
| PUT | `/v1/api/shipment/dispatch/homes/{trackingNumber}/address` | `DISPATCHER` | Correct a wrong address: `streetAddress` |
| GET | `/v1/api/shipment/dispatch/homes/returns` | `DISPATCHER` | Failed deliveries to confirm at the warehouse, per driver |
| POST | `/v1/api/shipment/dispatch/homes/returns` | `DISPATCHER` | Confirm parcels that a driver brings back: `driverId`, `trackingNumbers` |
| GET | `/v1/api/shipment/dispatch/collections` | `DISPATCHER` | Collections of the city: `toGive`, `withDriver`, and `toReceive` with the parcels and the cash of each driver |
| POST | `/v1/api/shipment/dispatch/collections/give` | `DISPATCHER` | Give visits to a driver, or change their driver: `driverId`, `collectionIds` |
| POST | `/v1/api/shipment/dispatch/collections/receive` | `DISPATCHER` | Confirm parcels and their exact cash: `driverId`, `trackingNumbers`, `cashReceived` |
| GET | `/v1/api/shipment/driver/deliveries` | `DELIVERY_PERSON` | His home deliveries: `toTake`, `toDeliver`, `toBringBack` |
| POST | `/v1/api/shipment/driver/deliveries/take` | `DELIVERY_PERSON` | Take parcels at the warehouse: `trackingNumbers` |
| POST | `/v1/api/shipment/driver/deliveries/{trackingNumber}/delivered` | `DELIVERY_PERSON` | `receivedBy` (`RECIPIENT` or `OTHER`), and `name` for `OTHER` |
| POST | `/v1/api/shipment/driver/deliveries/{trackingNumber}/failed` | `DELIVERY_PERSON` | `reason`; the answer tells what happens to the parcel next |
| GET | `/v1/api/shipment/driver/collections` | `DELIVERY_PERSON` | His `planned` visits, the parcels `toBringBack` and the `cash` that he has |
| POST | `/v1/api/shipment/driver/collections/{id}/quote` | `DELIVERY_PERSON` | Price for the real weight: `weightKg` |
| POST | `/v1/api/shipment/driver/collections/{id}/collect` | `DELIVERY_PERSON` | Create the shipment: `idChecked` (must be true), `weightKg`, `cashReceived` |
| POST | `/v1/api/shipment/driver/collections/{id}/failed` | `DELIVERY_PERSON` | `reason`; the answer tells what happens to the request next |
| GET | `/v1/api/shipment/driver/transport` | `DELIVERY_PERSON` | His round or trip on the road; 204 when there is none |
| GET | `/v1/api/shipment/admin/statistics?from={yyyy-MM-dd}&to={yyyy-MM-dd}` | `ADMIN` | Parcels of a period of 31 days at most: `total`, `days`, `cities` |
| GET | `/v1/api/shipment/public/{trackingNumber}` | public | Status, city codes and expected date of a shipment |
| GET | `/v1/api/shipment/client?group={group}` | `CUSTOMER` | Your own shipments, their `counts` and `toTakeBack`; `group` (`ALL` by default), `page` and `size` (20 by default, 50 at most) |
| GET | `/v1/api/shipment/client/{trackingNumber}` | `CUSTOMER` | Read one of your own shipments, with `lastDayToCollect`, `settlement`, `givenBackAt` and `goesToAgency` |
| GET | `/v1/api/tracking/agent/shipment-historique/{trackingNumber}` | `AGENT` | Full timeline |
| GET | `/v1/api/tracking/customer/shipment-historique/{trackingNumber}` | `CUSTOMER` | Timeline of your own shipment |
| GET | `/v1/api/payment/agent/day?date={yyyy-MM-dd}&onlyMine={true or false}` | `AGENT` | Cash of one day at the agency of the agent, latest first; today by default, 400 for a date in the future |
| GET | `/v1/api/payment/admin/statistics?from={yyyy-MM-dd}&to={yyyy-MM-dd}` | `ADMIN` | Cash of a period of 31 days at most: `received`, `givenBack`, `total`, `agencies` |
| GET | `/v1/api/network/regions` | logged in | Regions |
| GET | `/v1/api/network/cities?region={code}` | public | Cities; `region` is optional |
| GET | `/v1/api/network/cities/{code}` | logged in | One city |
| GET | `/v1/api/network/agencies?city={code}` | logged in | Active agencies of a city |
| GET | `/v1/api/network/agencies/{id}` | logged in | One agency, even when inactive |
| GET | `/v1/api/network/distance?from={code}&to={code}` | logged in | Estimated distance in km |
| GET | `/v1/api/network/admin/agencies` | `ADMIN` | All agencies; optional filters `city` and `active` |
| POST | `/v1/api/network/admin/agencies` | `ADMIN` | Create an agency |
| PUT | `/v1/api/network/admin/agencies/{id}` | `ADMIN` | Change the name, address and phone |
| PATCH | `/v1/api/network/admin/agencies/{id}/active` | `ADMIN` | Activate or deactivate |
| POST | `/v1/api/network/admin/cities` | `ADMIN` | Add a city and its warehouse |

`notification` exposes `POST /v1/api/notification/otp`, `/invitation` and `/password-code`, restricted to the `SERVICE` role; they are called by `identity` only.

`shipment` exposes `GET /v1/api/shipment/internal/{trackingNumber}/email`, restricted to the `SERVICE` role; it is called by `notification` only.

## Security

| Area | Implementation |
|---|---|
| Passwords | BCrypt |
| Tokens | JWT signed with an HMAC key. Claims: `sub`, `roles`, `name`, `userId`, the claims of the role (see Identity), expiry (default 1 hour) |
| Defense in depth | The gateway validates the JWT, then each service validates it again as an OAuth2 resource server and enforces roles (URL rules + `@PreAuthorize`). Anything not explicitly allowed is denied at the gateway. |
| Service-to-service | `identity` calls `notification` and `network` with a short-lived service token (`SERVICE` role), and so does `notification` for `shipment`. `shipment` forwards the caller's JWT to `identity` and `network`. |
| Data isolation | Customer reads filter on the `customerId` claim (shipments and tracking). Another customer's tracking number returns 404. A driver only sees his own parcels and visits; those of another driver return 404. A collection request of another agency returns 404 too. |
| Codes by email | 6 digits, `SecureRandom`, hashed at rest, 5-minute expiry, usable once, 5 wrong tries at most. Emails are masked in the responses. |
| Sessions | Stateless, CSRF disabled |
| Errors | JSON error bodies through custom authentication-entry-point and access-denied handlers, plus a global exception handler per service |
| Log hygiene | No personal data in the logs, only ids, tracking numbers, statuses and amounts. The gateway only accepts correlation IDs matching `[A-Za-z0-9_-]{1,64}` |

## Getting started

Prerequisites: Java 21.0.13 or later (older versions still have Morocco at UTC+1, which gives wrong delivery dates), Docker and Docker Compose.

1. Start the infrastructure:

   ```bash
   docker compose up -d
   ```

   | Component | Port |
   |---|---|
   | Oracle | 1521 |
   | Kafka | 9092 |
   | MongoDB | 27017 |
   | Mailpit (SMTP / web UI) | 1025 / 8025 |

2. Create a `.env` file in each service folder (they are loaded with `spring.config.import=optional:file:.env[.properties]`):

   | Service | Variables |
   |---|---|
   | `gateway` | `JWT_SECRET` |
   | `identity` | `JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` |
   | `shipment` | `JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` |
   | `network` | `JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (user `network`) |
   | `payment` | `JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (user `payment`) |
   | `tracking` | `JWT_SECRET`, `MONGO_URI` |
   | `notification` | `JWT_SECRET`; optional `FRONT_URL` for the links in the emails (default `http://localhost:4200`) |

   `JWT_SECRET` is read as a Base64 string.

   A new Oracle volume gets the `NETWORK` and `PAYMENT` schemas from `scripts/oracle/`. On an older volume, run the script of each missing schema once, after `docker compose up -d oracle`:

   ```bash
   docker compose exec -T oracle bash < scripts/oracle/01-create-network-user.sh
   docker compose exec -T oracle bash < scripts/oracle/02-create-payment-user.sh
   ```

   A database created before Flyway needs one special first start: see [Database migrations](#database-migrations).

3. Start the backend:

   ```bash
   scripts/start-backend.sh
   ```

   It builds the services whose code changed, then starts them one after the other (256 MB of heap at most for each) and waits until each one is UP. Logs are in `logs/<service>.log`.

   To save memory, give only the services you need. `discovery` always starts, and only the containers of these services must run:

   ```bash
   docker compose up -d oracle kafka mailpit
   scripts/start-backend.sh identity network notification gateway
   ```

   `payment` is optional: list the other services to start without it. The agencies work, only the cash of the day answers 503.

   With all the services running, `scripts/smoke-test.sh` checks the main paths: the admin creates the staff of Marrakech and Casablanca, each one chooses a password with the code received in Mailpit, an agent creates a shipment, cancels it and gives it back with its refund, a driver collects a parcel at home in Marrakech and brings it to the warehouse with its cash, then another shipment goes from `MAR-GUELIZ` to `CAS-MAARIF` until the recipient collects it, a third one is delivered at home in Casablanca at the second try, and a fourth one is refused, comes back and is given back with its return fee. The emails of each shipment must be in Mailpit, with the right address and subject, and no other. The customer activates an account the first time, then reads the shipments; the public URLs work without token. Each creation pays the price of its quote, and at the end the cash of the day of `MAR-GUELIZ` must have increased by the exact amount, without the cash collected at home. The statistics of the admin must have increased by the exact numbers of the run, and an agent gets 403. It can run again with the same accounts, at any time and on Sunday.

4. Stop it:

   ```bash
   scripts/stop-backend.sh
   ```

   Only the processes started by the start script are stopped. The containers keep running.

To run one service alone, use `./mvnw spring-boot:run` from its folder.

   All emails can be read in Mailpit at http://localhost:8025.

`identity`, `shipment`, `network` and `payment` create and update their tables at startup, with [Flyway](#database-migrations). `identity` creates the first admin from `ADMIN_EMAIL` and `ADMIN_PASSWORD` when none exists.

## Database migrations

`identity`, `network`, `shipment` and `payment` create their Oracle tables with Flyway, from the scripts of `src/main/resources/db/migration`. At each start, Flyway runs the scripts that are new for this database, then Hibernate only compares the tables with the entities (`ddl-auto=validate`): the service does not start when a column is missing or has another type.

- `V1__create_<service>_tables.sql` creates the tables. `V2__drop_enum_check_constraints.sql` drops the old check constraints that Hibernate created on the enum columns, which refused each new value.
- `identity` and `shipment` share one schema. Each service has its own history table, `flyway_schema_history_<service>`, and its scripts contain only its own tables.
- The unit tests use H2 without Flyway, because the scripts are for Oracle. `MigrationIT` runs them on a real Oracle.

**Add a migration**: change the entity, and add a new file with the next number, for example `V3__add_customer_language.sql`. Never change a file that already ran: Flyway keeps its checksum, and the service would not start. A new column on a table with rows must be nullable or have a default value. Then run `./mvnw test -Dtest=MigrationIT` in the service.

The keys, the foreign keys and some unique constraints have a clear name (`pk_users`, `fk_customers_user`) only on a database created by Flyway: on an older one, they have names given by Hibernate or Oracle. A migration that drops one of them must find it in `user_constraints`, as V2 does.

**First start on a database created before Flyway** (one time only): its tables already exist, so mark them as version 1. Make a backup first, then:

```bash
docker compose up -d oracle kafka
SPRING_FLYWAY_BASELINEVERSION=1 scripts/start-backend.sh identity network shipment payment
```

V1 does not run, V2 runs, and the rows do not change. The next starts need no variable. Never give this variable on a new database that already has the tables of another service: V1 would not run.

Without the variable, this first start fails on V1 with `ORA-00955` (the name is already used) and changes no table, but the history of the service then exists and the variable has no effect any more. Drop only this history table, `DROP TABLE "flyway_schema_history_<service>"`, and start again with the variable.

**If a migration fails**: Oracle has no rollback for the changes of tables, so the statements before the error stay, and Flyway refuses to start the service until it is repaired.

1. Read the error in `logs/<service>.log`: it gives the file, the line and the ORA code.
2. Connect with the user of the service, and undo by hand the statements that ran before the error.
3. Delete the failed line of the history. The names need the quotes:

   ```sql
   DELETE FROM "flyway_schema_history_<service>" WHERE "success" = 0;
   COMMIT;
   ```

4. Correct the file, which never succeeded on this database, and start the service again. If it already succeeded on another one, add a new file instead.

To avoid most of this, write one change of table per file. Never run Flyway `clean`, which deletes the whole schema: it is disabled.

## Tests

```bash
./mvnw test      # from each service folder
```

- `identity`: customer, staff, drivers, password, login, customer activation and JWT tests, on H2 with real transactions.
- `shipment`: price, date and status unit tests, plus API tests on H2 (quote, creation, cancel, full paths, rounds, trips, arrivals, agency desk, home deliveries, collections at home, driver, cash, customer list, public page, data of the emails, statistics, simultaneous requests, access); the other services and Kafka are mocked.
- `tracking`: controller, service and exception handler tests. The Kafka consumer test uses Testcontainers (Kafka, MongoDB) and runs only with `./mvnw test -Dtest=ShipmentEventConsumerIT`.
- `identity`, `network`, `shipment`, `payment`: `MigrationIT` tests the Flyway scripts with Testcontainers (Oracle, about 2 GB of memory and 3 GB of disk). It runs only with `./mvnw test -Dtest=MigrationIT`, one service at a time on a small laptop.
- `network`: API, security, distance and starting data tests on H2.
- `payment`: consumer, cash of the day, statistics and access tests on H2. The test with a real Kafka uses Testcontainers and runs only with `./mvnw test -Dtest=CashEventConsumerIT`.
- `gateway`: application context test and route tests (`network`, `staff`, `payment`, public URLs).
- `notification`: codes, content of the 7 emails in both languages, ignored events, answers of `shipment` and of a mail server. The test with a real Kafka and a fake mail server (GreenMail) uses Testcontainers and runs only with `./mvnw test -Dtest=ShipmentEmailIT`.
- `discovery`: application context test only.
- `frontend`: `npm test -- --watch=false`, pages tested in the real router with a fake backend.

## CI/CD

`.github/workflows/ci.yml` runs on every push, and on the pull requests to `main`:

1. The unit tests of the 8 services, without the `*IT` tests, and the lint, the tests and the build of the frontend. No `.env` is needed.
2. The migrations of `identity`, `network`, `shipment` and `payment` on a real Oracle (`MigrationIT`).
3. When all of them pass, one Docker image per application is built.
4. Only on a push to `main`, the images are published to `ghcr.io/eddsaad/trackflow/<application>`, with the tags `latest` and the SHA of the commit.

To build one image:

```bash
docker build -t trackflow/discovery discovery
```

An image contains no `.env`: give the variables of [Getting started](#getting-started) when you start it. The addresses are `localhost` by default, so also set `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE` (`EUREKA_URL` for `gateway`), `SPRING_KAFKA_BOOTSTRAP_SERVERS` and `SPRING_MAIL_HOST` for the services that use them. The `frontend` image listens on port 80 and sends `/v1` to `GATEWAY_URL` (default `http://gateway:8083`).

## Tech stack

Java 21, Spring Boot 4, Spring Security (OAuth2 resource server), Spring Data JPA, Spring Data MongoDB, Spring Kafka, Spring Cloud Gateway (WebMVC), Resilience4j, Netflix Eureka, jjwt, Spring Mail, Thymeleaf, OpenFeign, Oracle (ojdbc11), Flyway, MongoDB, Apache Kafka, Testcontainers, Lombok, Maven, Docker Compose.
