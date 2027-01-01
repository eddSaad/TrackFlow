# TrackFlow

[![CI](https://github.com/eddSaad/TrackFlow/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/eddSaad/TrackFlow/actions/workflows/ci.yml)

TrackFlow follows a parcel from the agency (or the sender's home) to the recipient, for a fictional Moroccan delivery company. It covers the work of the agents, the dispatchers, the drivers and the admin, and customers can follow their parcels online.

The backend is made of Spring Boot microservices that communicate with Kafka events and REST calls. The frontend is an Angular application in English, French and Arabic.

This is a student project. It runs locally and is not deployed yet.

## What each user can do

| User | Main actions |
|---|---|
| Customer | Activate an account, follow their own parcels, or track any parcel with its number and no account |
| Agent | Quote a price, create or cancel a shipment, record a home collection, hand over a parcel, check the cash of the day |
| Dispatcher | Send the rounds and the trips between cities, give parcels to drivers, confirm what arrives at the warehouse |
| Driver | See their own parcels on a phone, deliver or collect them, give the reason of a failed delivery |
| Admin | Manage the staff and the agencies, read the statistics of a period |

## Architecture

```mermaid
flowchart TD
  front["Angular"] -->|"REST + JWT"| gateway["Gateway"]
  gateway --> identity["Identity"]
  gateway --> shipment["Shipment"]
  gateway --> tracking["Tracking"]
  gateway --> network["Network"]
  gateway --> payment["Payment"]
  shipment -->|"REST"| identity
  shipment -->|"REST"| network
  identity -->|"REST"| network
  identity -->|"REST"| notification["Notification"]
  notification -->|"REST"| shipment
  shipment -->|"events"| kafka(["Kafka"])
  kafka --> tracking
  kafka --> payment
  kafka --> notification
```

| Service | Port | Role | Storage |
|---|---|---|---|
| `gateway` | 8083 | Single entry point: JWT check, routes, circuit breakers | none |
| `identity` | 8081 | Accounts, customers, staff, login | Oracle |
| `shipment` | 8085 | Shipments, prices, rounds, deliveries, collections | Oracle |
| `tracking` | 8082 | History of each parcel, built from the events | MongoDB |
| `payment` | 8087 | Cash received and given back | Oracle |
| `network` | 8086 | Regions, cities, agencies, distances | Oracle |
| `notification` | 8084 | Emails in French and Arabic | none |
| `discovery` | 8761 | Eureka server | none |

## Technical choices

### An event is never lost when Kafka is down

`shipment` saves the event in the same transaction as the parcel (transactional outbox). A relay then sends it to Kafka every 2 seconds.

### A duplicate event changes nothing

`tracking` uses the event id as the document id, and `payment` saves one movement per event id. An event that arrives twice is ignored. Events that cannot be processed go to a dead-letter topic.

### A double click does not create two shipments

Each creation has a `requestId`. The same request sent again returns the first shipment.

### Two people cannot change the same parcel at once

Shipments use optimistic locking. One action succeeds, the other gets HTTP 409 and nothing is saved.

### One stopped service does not stop the others

The gateway has circuit breakers on `shipment`, `tracking`, `network` and `payment`. The agencies can also work while `payment` is stopped: the cash movements arrive when it starts again.

### Access is checked twice

The gateway validates the JWT, then each service validates it again and checks the role. A customer who asks for someone else's parcel gets a 404. Logs contain no personal data.

## Tech stack

| Part | Tools |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Security, Spring Data JPA and MongoDB, Spring Kafka, Spring Cloud Gateway, Resilience4j, Eureka |
| Frontend | Angular 22, TypeScript |
| Data | Oracle, MongoDB, Apache Kafka |
| Tests | JUnit, H2, Testcontainers, Angular tests with a fake backend |
| Delivery | Docker, GitHub Actions, GitHub Container Registry |

## Run it locally

You need Docker, Java 21.0.13 or later, and Node 22.22.3 or later (24.15 or later for Node 24).

1. Start Oracle, Kafka, MongoDB and Mailpit:

   ```bash
   docker compose up -d
   ```

2. In each service folder that has a `.env.example`, copy it to `.env` and fill it in. The [setup guide](docs/REFERENCE.md#getting-started) explains each variable. `JWT_SECRET` must be the same everywhere. To create one:

   ```bash
   openssl rand -base64 32
   ```

3. Start the backend. The script builds the services, then starts them one by one with a small heap:

   ```bash
   scripts/start-backend.sh
   ```

4. Start the frontend:

   ```bash
   cd frontend
   npm install
   npm start
   ```

Open http://localhost:4200. The emails, with the activation codes, are in Mailpit at http://localhost:8025.

To stop the backend, run `scripts/stop-backend.sh`. The containers keep running.

## Tests

```bash
./mvnw test                     # in a service folder
npm test -- --watch=false       # in frontend/
scripts/smoke-test.sh           # full paths, with all the services running
```

On every push, GitHub Actions runs the tests of the 8 services, then the lint, tests and build of the frontend. If they pass, it builds 9 Docker images. Only a push to `main` publishes them.

The tests with a real Kafka or MongoDB use Testcontainers. They run by hand, not in GitHub Actions.

## More documentation

- [Reference](docs/REFERENCE.md): business rules, prices, parcel statuses, full API, security and settings
- [Frontend](frontend/README.md): pages, routes and folders

## Author

Saad Eddine Ait Abd, computer engineering student at ENSA Marrakech. [LinkedIn](https://www.linkedin.com/in/ait-abd-saad-eddine)
