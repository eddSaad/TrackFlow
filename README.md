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
- Roles: `ADMIN`, `CUSTOMER`, `AGENT`, `DELIVERY_PERSON`, `SERVICE`.
- Login with email and password. An admin creates agent accounts (`/register`).
- Account claim flow for customers created by an agent: find the customer by ID → choose a masked contact (email or phone) → verify the contact value → receive a 6-digit code → set a password.
  - Registration session valid 15 minutes; code valid 5 minutes.
  - The code is generated with `SecureRandom` and stored hashed (BCrypt).
  - Delivery goes through `notification` by email. The phone channel is declared but reports itself as unavailable.

**Gateway** (`gateway`)
- Routes: `/v1/api/auth/**` and `/v1/api/customer/**` → identity, `/v1/api/shipment/**` → shipment, `/v1/api/tracking/**` → tracking.
- Resilience4j circuit breaker on the shipment and tracking routes (10-call window, 5 minimum calls, 50 % failure threshold, 10 s open state). When open, a fallback returns HTTP 503 with a JSON message.
- Timeouts: 2 s connect, 10 s read.
- `X-Correlation-ID` filter: validates or generates the ID, puts it in the logging context, returns it in the response and forwards it downstream.
- CORS with configurable origins (`cors.allowed-origins`).
- Actuator: `health` is public, other actuator endpoints require `ADMIN`.

## API

All paths below are called through the gateway.

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/v1/api/auth/register` | `ADMIN` | Create an agent account |
| POST | `/v1/api/auth/login` | public | Returns a Bearer JWT |
| POST | `/v1/api/auth/registration/start` | public | Start the account claim flow with ID type and number |
| POST | `/v1/api/auth/registration/verify-contact` | public | Confirm the contact channel and value, sends a code |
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

`notification` exposes `POST /v1/api/notification/otp`, restricted to the `SERVICE` role; it is called by `identity` only.

## Security

| Area | Implementation |
|---|---|
| Passwords | BCrypt |
| Tokens | JWT signed with an HMAC key. Claims: `sub`, `roles`, `customerId` (customers), expiry (default 1 hour) |
| Defense in depth | The gateway validates the JWT, then each service validates it again as an OAuth2 resource server and enforces roles (URL rules + `@PreAuthorize`). Anything not explicitly allowed is denied at the gateway. |
| Service-to-service | `identity` calls `notification` with a short-lived service token (`SERVICE` role). `shipment` forwards the caller's JWT to `identity`. |
| Data isolation | Customer reads filter on the `customerId` claim (shipments and tracking). Another customer's tracking number returns 404. |
| Registration codes | 6 digits, `SecureRandom`, hashed at rest, 5-minute expiry, cleared after use. Contact options are masked in the response. |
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
   | `tracking` | `JWT_SECRET`, `MONGO_URI` |
   | `notification` | `JWT_SECRET` (see `notification/.env.example`) |

   `JWT_SECRET` is read as a Base64 string.

3. Start each service from its folder:

   ```bash
   ./mvnw spring-boot:run
   ```

   Verification emails can be read in Mailpit at http://localhost:8025.

`identity` and `shipment` update their schema at startup (`spring.jpa.hibernate.ddl-auto=update`). `identity` creates the first admin from `ADMIN_EMAIL` and `ADMIN_PASSWORD` when none exists.

## Tests

```bash
./mvnw test      # from each service folder
```

- `identity`: controller, service, JWT filter, exception handler and integration tests.
- `shipment`: unit tests for the service, plus integration tests for event publishing and retry.
- `tracking`: controller, service and exception handler tests, plus a Kafka consumer integration test using Testcontainers (Kafka, MongoDB).
- `gateway`, `notification`, `discovery`: application context test only.

## Tech stack

Java 21, Spring Boot 4, Spring Security (OAuth2 resource server), Spring Data JPA, Spring Data MongoDB, Spring Kafka, Spring Cloud Gateway (WebMVC), Resilience4j, Netflix Eureka, jjwt, Spring Mail, Oracle (ojdbc11), MongoDB, Apache Kafka, Testcontainers, Lombok, Maven, Docker Compose.
