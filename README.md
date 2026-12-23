# TrackFlow

Shipment tracking platform for a fictional logistics company. Agents register shipments and update their status, customers follow their own parcels, and every status change is recorded as an event and turned into a tracking timeline.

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
   │ notification │     shipment.status-changed ────────┘
   │ (SMTP email) │
   └──────────────┘
```

| Service | Port | Role | Storage |
|---|---|---|---|
| `gateway` | 8083 | Single entry point: JWT validation, routing, circuit breakers, CORS, correlation ID | none |
| `identity` | 8081 | Users, customers, registration, login, JWT issuance | Oracle |
| `shipment` | 8085 | Shipment lifecycle, status history, event publishing | Oracle |
| `tracking` | 8082 | Consumes shipment events, serves the tracking timeline | MongoDB |
| `notification` | 8084 | Sends verification codes by email (internal, service-to-service only) | none |
| `network` | 8086 | Regions, cities, warehouses, agencies, estimated distance between cities | Oracle (own `NETWORK` schema) |
| `discovery` | 8761 | Eureka server | none |

Infrastructure for local development (`docker-compose.yaml`): Oracle Free, Kafka (KRaft, single node), MongoDB 7, Mailpit (local SMTP, web UI on port 8025).

## Features

**Shipments** (`shipment`)
- An agent creates a shipment for a customer identified by ID type (`CIN` / `PASSPORT`) and ID number. The customer is looked up in `identity`, or created if unknown (`find-or-create`).
- Unique tracking number in the format `TF-<yyyyMMdd>-<8 hex characters>`. The call to `identity` is retried twice when it answers 503.
- Estimated delivery date: creation date + 15 days (fixed).
- Status lifecycle enforced in the domain model; an invalid transition returns HTTP 409.

  ```
  CREATED          → PICKED_UP, CANCELED
  PICKED_UP        → IN_TRANSIT, FAILED
  IN_TRANSIT       → OUT_FOR_DELIVERY, FAILED
  OUT_FOR_DELIVERY → DELIVERED, FAILED
  FAILED           → OUT_FOR_DELIVERY, RETURNED
  ```
- Every transition is stored in a status history table. Optimistic locking (`@Version`) on the shipment.
- Customers can only read their own shipments (the shipment is looked up by tracking number **and** the `customerId` claim of the JWT).

**Events** (`shipment` → Kafka → `tracking`)
- Topics: `shipment.created`, `shipment.status-changed`, keyed by tracking number (ordering per shipment).
- Transactional outbox: the event is saved in the same transaction as the shipment, then a relay sends it to Kafka every 2 seconds. Producer: `acks=all`, idempotence enabled.
- `tracking` stores one `TrackingEvent` document per event, using the `eventId` as the document id. A replayed event raises a duplicate-key error and is ignored.
- Failed consumption: retried 3 times with a 1 second back-off, then sent to the dead-letter topics `shipment.created.DLT` and `shipment.status-changed.DLT`.
- Timeline endpoints return events ordered by time; customers only see the timeline of their own shipments.

**Identity** (`identity`)
- Roles:

  | Role | Works in | JWT claims, besides `sub`, `roles` and `name` |
  |---|---|---|
  | `ADMIN` | everywhere | |
  | `AGENT` | one agency | `agencyId`, `cityCode` (city of the agency) |
  | `DISPATCHER` | one city | `cityCode` |
  | `DELIVERY_PERSON` | one city, with a `driverType`: `MOTORBIKE`, `VAN` or `INTERCITY` | `cityCode`, `driverType` |
  | `CUSTOMER` | | `customerId` |
  | `SERVICE` | calls between services only | |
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
- Routes: `/v1/api/auth/**`, `/v1/api/staff/**` and `/v1/api/customer/**` → identity, `/v1/api/shipment/**` → shipment, `/v1/api/tracking/**` → tracking, `/v1/api/network/**` → network.
- Resilience4j circuit breaker on the shipment, tracking and network routes (10-call window, 5 minimum calls, 50 % failure threshold, 10 s open state). When open, a fallback returns HTTP 503 with a JSON message.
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
| POST | `/v1/api/customer/find-or-create` | `AGENT` | Find or create a customer by ID |
| POST | `/v1/api/shipment/agent/add-shipment` | `AGENT` | Create a shipment |
| GET | `/v1/api/shipment/agent/{trackingNumber}` | `AGENT` | Read any shipment |
| PATCH | `/v1/api/shipment/agent/updateStatus` | `AGENT` | Change a shipment status |
| GET | `/v1/api/shipment/client/{trackingNumber}` | `CUSTOMER` | Read one of your own shipments |
| GET | `/v1/api/tracking/agent/shipment-historique/{trackingNumber}` | `AGENT` | Full timeline |
| GET | `/v1/api/tracking/customer/shipment-historique/{trackingNumber}` | `CUSTOMER` | Timeline of your own shipment |
| GET | `/v1/api/network/regions` | logged in | Regions |
| GET | `/v1/api/network/cities?region={code}` | logged in | Cities; `region` is optional |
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

## Security

| Area | Implementation |
|---|---|
| Passwords | BCrypt |
| Tokens | JWT signed with an HMAC key. Claims: `sub`, `roles`, `name`, the claims of the role (see Identity), expiry (default 1 hour) |
| Defense in depth | The gateway validates the JWT, then each service validates it again as an OAuth2 resource server and enforces roles (URL rules + `@PreAuthorize`). Anything not explicitly allowed is denied at the gateway. |
| Service-to-service | `identity` calls `notification` and `network` with a short-lived service token (`SERVICE` role). `shipment` forwards the caller's JWT to `identity`. |
| Data isolation | Customer reads filter on the `customerId` claim (shipments and tracking). Another customer's tracking number returns 404. |
| Codes by email | 6 digits, `SecureRandom`, hashed at rest, 5-minute expiry, usable once, 5 wrong tries at most. Emails are masked in the responses. |
| Sessions | Stateless, CSRF disabled |
| Errors | JSON error bodies through custom authentication-entry-point and access-denied handlers, plus a global exception handler per service |
| Log hygiene | The gateway only accepts correlation IDs matching `[A-Za-z0-9_-]{1,64}` |

## Getting started

Prerequisites: Java 21, Docker and Docker Compose.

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
   | `tracking` | `JWT_SECRET`, `MONGO_URI` |
   | `notification` | `JWT_SECRET`; optional `FRONT_URL` for the links in the emails (default `http://localhost:4200`) |

   `JWT_SECRET` is read as a Base64 string.

   A new Oracle volume gets the `NETWORK` schema from `scripts/oracle/`. On an older volume, create it once:

   ```bash
   docker compose exec -T oracle bash < scripts/oracle/01-create-network-user.sh
   ```

3. Start the backend:

   ```bash
   scripts/start-backend.sh
   ```

   It builds the services whose code changed, then starts them one after the other (256 MB of heap at most for each) and waits until each one is UP. Logs are in `logs/<service>.log`.

   To save memory, give only the services you need. `discovery` always starts, and only the containers of these services must run:

   ```bash
   docker compose up -d oracle mailpit
   scripts/start-backend.sh identity network notification gateway
   ```

   With all the services running, `scripts/smoke-test.sh` checks the main path: the admin creates an agent, the agent chooses a password with the code received in Mailpit, then creates a shipment.

4. Stop it:

   ```bash
   scripts/stop-backend.sh
   ```

   Only the processes started by the start script are stopped. The containers keep running.

To run one service alone, use `./mvnw spring-boot:run` from its folder.

   All emails can be read in Mailpit at http://localhost:8025.

`identity`, `shipment` and `network` update their schema at startup (`spring.jpa.hibernate.ddl-auto=update`). `identity` creates the first admin from `ADMIN_EMAIL` and `ADMIN_PASSWORD` when none exists.

## Tests

```bash
./mvnw test      # from each service folder
```

- `identity`: staff, password, login, customer activation and JWT tests, on H2 with real transactions.
- `shipment`: unit tests for the service and the request validation, plus integration tests for event publishing and retry.
- `tracking`: controller, service and exception handler tests, plus a Kafka consumer integration test using Testcontainers (Kafka, MongoDB).
- `network`: API, security, distance and starting data tests on H2.
- `gateway`: application context test and route tests (`network`, `staff`).
- `notification`: email tests.
- `discovery`: application context test only.

## Tech stack

Java 21, Spring Boot 4, Spring Security (OAuth2 resource server), Spring Data JPA, Spring Data MongoDB, Spring Kafka, Spring Cloud Gateway (WebMVC), Resilience4j, Netflix Eureka, jjwt, Spring Mail, Oracle (ojdbc11), MongoDB, Apache Kafka, Testcontainers, Lombok, Maven, Docker Compose.
