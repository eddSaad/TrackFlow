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
src/app/core/auth/    login API, session, guards, HTTP interceptor
src/app/core/i18n/    translation loader, language service
src/app/core/http/    HTTP status to error type, small request helpers
src/app/core/network/    regions, cities and agencies API, agency code
src/app/core/staff/   staff API and models
src/app/core/customers/  customer search by ID
src/app/core/shipments/  shipment and tracking APIs, calls, models
src/app/core/transports/ agency desk and dispatch APIs, models
src/app/core/time/    day and time of the agencies (Africa/Casablanca)
src/app/shared/format/   dates and numbers in the current language
src/app/shared/forms/    validation messages, text rules, base of the fields
src/app/shared/parcels/  selection of parcels in a table, their badges
src/app/shared/ui/    layout of the workspaces, page header, page of lists, tabs, dialogs, fields, badges, notices, icons, logo
src/app/shared/testing/  real router and fake backend for the page tests
src/app/features/     pages: auth (login, activate, set-password), agent, dispatcher, admin, home
```

| Route                              | Page                                                          | Access     |
| ---------------------------------- | ------------------------------------------------------------- | ---------- |
| `/set-password`                    | first password of an employee, or a new one                   | public     |
| `/agent/shipments/new`             | create a shipment, see its price and its tracking number      | AGENT      |
| `/agent/shipments/:trackingNumber` | details, history, calls and actions of a shipment             | AGENT      |
| `/agent/desk`                      | parcels of the agency: to send, arriving, ready, to give back | AGENT      |
| `/dispatcher/rounds`               | send the rounds of the agencies, planned or extra             | DISPATCHER |
| `/dispatcher/arrivals`             | confirm the parcels of a van or a truck that is back          | DISPATCHER |
| `/dispatcher/trips`                | choose the parcels and start the trips to other cities        | DISPATCHER |
| `/admin/agencies`                  | list, add, edit, deactivate the agencies                      | ADMIN      |
| `/admin/staff`                     | list, add, edit, invite, deactivate the staff                 | ADMIN      |
