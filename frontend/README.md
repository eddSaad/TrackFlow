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
src/app/core/http/    HTTP status to error type
src/app/core/shipments/  shipment and tracking APIs, models, allowed status changes
src/app/shared/format/   dates and numbers in the current language
src/app/shared/forms/    validation messages
src/app/shared/ui/    logo, language switcher, icon, status badge, notice, text field
src/app/features/     pages: auth/login, auth/activate, agent, home
```
