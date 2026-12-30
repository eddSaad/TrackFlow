# TrackFlow Express

## Front end

Angular 22 application. It needs Node `^22.22.3`, `^24.15.0` or `>=26`.

| Task    | Command                                      |
| ------- | -------------------------------------------- |
| Install | `npm install`                                |
| Start   | `npm start`, then open http://localhost:4200 |
| Test    | `npm test -- --watch=false`                  |
| Lint    | `npm run lint`                               |
| Build   | `npm run build` (output in `dist/`)          |

In development, `proxy.conf.json` sends `/v1` to the gateway at http://localhost:8083, so the backend must be running.

```
public/i18n/          translations: en, fr, ar (same keys in each file)
src/styles/           design tokens and base styles
src/app/core/auth/    login and activation APIs, session, guards, HTTP interceptor, calls without a token
src/app/core/i18n/    translation loader, language service
src/app/core/http/    HTTP status to error type, small request helpers
src/app/core/network/    regions, cities and agencies API, agency code
src/app/core/staff/   staff API and models
src/app/core/customers/  customer search by ID
src/app/core/shipments/  shipment and tracking APIs (agent, customer, public), calls, models
src/app/core/payments/  cash of the day: API and models
src/app/core/transports/ agency desk and dispatch APIs, models
src/app/core/deliveries/ home deliveries: APIs of the driver and of the dispatcher, maximum weights, models
src/app/core/collections/ home collections: APIs of the agent, of the dispatcher and of the driver, days of a visit, models
src/app/core/statistics/ statistics of the admin: APIs of the parcels and of the cash, models
src/app/core/time/    day and time of the agencies (Africa/Casablanca)
src/app/shared/format/   dates and numbers in the current language
src/app/shared/forms/    validation messages, text rules, base of the fields
src/app/shared/parcels/  selection of parcels or visits in a table, their badges
src/app/shared/collections/ day, half-day and hours of a visit
src/app/shared/ui/    layout of the workspaces, headers, page of lists, search of a parcel, price, tabs, dialogs, fields, badges, notices, icons, logo
src/app/shared/testing/  real router and fake backend for the page tests
src/app/features/     pages: auth (login, activate, set-password), agent, dispatcher, driver, admin, customer, track
```

| Route                                 | Page                                                          | Access                                |
| ------------------------------------- | ------------------------------------------------------------- | ------------------------------------- |
| `/set-password`                       | first password of an employee, or a new one                   | public                                |
| `/activate`                           | first login of a customer: identity, email, code, password    | public                                |
| `/track`, `/track/:trackingNumber`    | follow a parcel without an account                            | public                                |
| `/customer/shipments`                 | parcels that the customer sent, and the ones to take back     | CUSTOMER                              |
| `/customer/shipments/:trackingNumber` | steps, history and details of a parcel                        | CUSTOMER                              |
| `/agent/shipments/new`                | create a shipment: price, cash received, tracking number      | AGENT                                 |
| `/agent/shipments/:trackingNumber`    | details, history, calls and actions of a shipment             | AGENT                                 |
| `/agent/desk`                         | parcels of the agency: to send, arriving, ready, to give back | AGENT                                 |
| `/agent/collections`                  | home collections: planned, to call again, finished today      | AGENT                                 |
| `/agent/collections/new`              | request of a sender who calls, with what to tell them         | AGENT                                 |
| `/agent/cash`                         | cash received and given back at the agency, one day at a time | AGENT                                 |
| `/dispatcher/rounds`                  | send the rounds of the agencies, planned or extra             | DISPATCHER                            |
| `/dispatcher/arrivals`                | confirm the parcels of a van, a truck or a failed delivery    | DISPATCHER                            |
| `/dispatcher/trips`                   | choose the parcels and start the trips to other cities        | DISPATCHER                            |
| `/dispatcher/homes`                   | give the home deliveries to the drivers, correct an address   | DISPATCHER                            |
| `/dispatcher/collections`             | give the visits to the drivers, receive the parcels and cash  | DISPATCHER                            |
| `/driver/deliveries`                  | home deliveries: to take, to deliver, to bring back           | DELIVERY_PERSON, `MOTORBIKE` or `VAN` |
| `/driver/deliveries/:trackingNumber`  | call, map, then delivered or failed                           | DELIVERY_PERSON, `MOTORBIKE` or `VAN` |
| `/driver/collections`                 | cash with the driver, visits to do, parcels to bring back     | DELIVERY_PERSON, `MOTORBIKE` or `VAN` |
| `/driver/collections/:id`             | call, map, then collect the parcel or say why not             | DELIVERY_PERSON, `MOTORBIKE` or `VAN` |
| `/driver/round`                       | round of the agencies, to read only                           | DELIVERY_PERSON, `VAN`                |
| `/driver/trip`                        | trip to another city, to read only                            | DELIVERY_PERSON, `INTERCITY`          |
| `/driver/log-in-again`                | for a token without the driver type                           | DELIVERY_PERSON                       |
| `/admin/statistics`                   | numbers of the last 7 or 30 days (`?days=30`), day and city   | ADMIN                                 |
| `/admin/agencies`                     | list, add, edit, deactivate the agencies                      | ADMIN                                 |
| `/admin/staff`                        | list, add, edit, invite, deactivate the staff                 | ADMIN                                 |
