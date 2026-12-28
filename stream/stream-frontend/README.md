# Arena Live: Angular frontend of STREAM-SERVICE

Angular 22, standalone components and signals. It uses the existing STREAM REST and STOMP APIs.

## Run it

Needs Node.js 22.22.3+, 24.15+ or 26+ (check with `node -v`). Ports: app 4200, STREAM 8085, Keycloak 8180.

1. In `stream-platform`: `docker compose up -d postgres redis rabbitmq keycloak mediamtx`
2. In IntelliJ: start Eureka, Config Server and STREAM as you do today.
3. Here:

```
npm ci
npm start
```

Open http://localhost:4200 (not 127.0.0.1: the Twitch player and Keycloak expect `localhost`).

OneDrive can lock files while npm installs. If `npm ci` fails with EPERM or EBUSY, pause OneDrive sync and run it again.

```
npm test -- --watch=false    # unit tests
npm run build                # production build, output in dist/stream-frontend/browser
```

## Test accounts (local realm, password `password`)

player1, player2 (stream and chat) · coach1, org1 (chat) · admin1 (everything) · visitor1 (read only)

## Configuration

| Setting | File |
|---|---|
| API URL, WebSocket URL, Keycloak URL/realm/client | `src/environments/environment.ts` |
| Where `/api` is forwarded in development | `proxy.conf.json` (port 8085; use the Gateway port to go through it) |
| Production addresses | `src/environments/environment.prod.ts` (replace `CHANGE-ME`) |

* **CORS:** none needed in development, because the dev server proxies `/api`. The WebSocket goes straight to 8085, which already allows `http://localhost:4200`.
* **Registration** is off in the realm. To enable it: Keycloak admin > realm `gaming` > Realm settings > Login > User registration. Give new users a default role (PLAYER), then set `registrationEnabled: true`.
* **Production** also needs the web server to return `index.html` for unknown paths, and to serve `/api` on the same origin (or CORS added to the backend).

## Pages

| Route | Access | Content |
|---|---|---|
| `/streams` | everyone | featured stream, popular games, search, filters, sorting, pages |
| `/streams/:id` | everyone | player, details, viewer count, live chat |
| `/streams/:id/replays` | everyone; owner and admin edit | replay list, add, edit, delete |
| `/dashboard` | PLAYER, ADMIN | totals, live stream, ready to start, history |
| `/dashboard/streams`, `/new`, `/:id/edit` | PLAYER, ADMIN | my streams, start, stop, create and edit with OBS steps |
| `/dashboard/streams/:id/broadcast` | owner of a native stream | OBS address and key, connection status, preview, end stream |
| `/dashboard/replays` | PLAYER, ADMIN | ended streams and their replays |
| `/admin`, `/admin/streams/:id` | ADMIN | totals, search, delete streams, moderate chat |

## Native player

`shared/native-player.ts` plays native streams: WebRTC first (under a second of delay), then HLS (a few seconds) when WebRTC shows
no picture. The WebRTC reader in `src/vendor/mediamtx` is the official one of MediaMTX v1.23.0, unmodified (MIT). HLS uses `hls.js`.

## Structure

```
src/app/
  core/          auth (keycloak-js), error messages, toasts
  models/        types matching the backend DTOs
  services/      REST clients and the STOMP connection
  interceptors/  adds the JWT to /api calls only
  guards/        role checks (the backend still enforces them)
  shared/        cards, player, chat, dialogs, pipes
  features/      one folder per page area
  layout/        header and sidebar
```

## Limits

* Featured stream and popular games are computed from the live streams; there is no categories API. A game is the category.
* "Recent history", totals and time streamed are computed from `my-streams`; there is no statistics API.
* The admin list shows non-deleted streams. The API does not say which records are deleted, so only their number is shown ("Removed").
* There is no API to list all replays, so "My replays" goes through your ended streams.
* A broadcast appears only while OBS is sending to Twitch or YouTube. "Start" in this app changes the status here; it does not start OBS.
* Stream drafts are visible through the public list under "All", as the current backend allows.
