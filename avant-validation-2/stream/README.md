# STREAM-SERVICE (Phase 2: backend)

Java 17, Spring Boot 4.1.4, Spring Cloud 2025.1.6, port 8085.

Streams come from Twitch, from YouTube, or straight from OBS Studio: see [Native broadcasting](#native-broadcasting).

## Versions

| Choice | Note |
| --- | --- |
| Boot 4.1.4 | Latest 4.1.x, supports Java 17 to 26 |
| Cloud 2025.1.6 | Latest 2025.1.x. Its announcement names Boot 4.0.11 as its base; 2025.1.2 introduced 4.1 support. If startup reports a compatibility error, send it before changing versions |

## Known limitation: WebSocket through Gateway MVC

Gateway Server MVC 5.0.x (Cloud 2025.1.x) cannot proxy WebSockets. Support appears in 5.1.0
(Cloud 2026.0.x, which needs Boot 4.2.x). REST routing is unaffected. Nothing has been changed for this:
STREAM-SERVICE exposes `/ws` as designed. The team must choose:

1. **Recommended:** move all services and the gateway to Boot 4.2.x and Cloud 2026.0.x (Java 17 still works).
2. Stay on 4.1 and let Angular open the WebSocket directly on `ws://localhost:8085/ws`.

## Project layout

| Path | What it holds |
| --- | --- |
| `pom.xml` | Versions for all three modules |
| `stream-service/` | The microservice |
| `eureka-server/`, `config-server/` | Local stand-ins for the shared services |
| `config-repo/` | Files served by the Config Server |
| `infra/` | Keycloak realm, gateway route snippet, MediaMTX configuration and hooks |
| `tools/` | Smoke test and chat test page |

Inside `stream-service/src/main/java/com/gaming/stream`, in the order the service was built:

1. `enums`, `entity`, `repository` and `db/migration`: the four tables of Phase 1. Entity `StreamSession` maps table `stream`.
2. `dto`, `exception`: request and response shapes, errors as ProblemDetail.
3. `security`: validates the JWT and maps `realm_access.roles`.
4. `service`: rules (ownership, status flow, URL allowlist, spam, viewer presence).
5. `controller`: the REST endpoints.
6. `messaging`: the event is saved with the status change, then a relay publishes it.
7. `websocket`: STOMP chat, token on CONNECT, session closed when the token expires.
8. `media`: native broadcasting (keys, answers to the media server, live status, recordings).

## Run it on Windows with IntelliJ IDEA

**Need:** JDK 17, IntelliJ IDEA, Docker Desktop (running).

1. Unzip, then in IntelliJ: File > Open > the `stream-platform` folder, and trust the Maven project.
2. File > Project Structure > Project SDK: **17**. Settings > Build Tools > Maven > Runner > JRE: **17**.
   Settings > Build > Compiler > Annotation Processors: enable.
3. Start the dependencies (IntelliJ terminal, project root):

   ```powershell
   docker compose up -d --build
   docker compose ps
   ```

4. Build and test. Maven tool window > `stream-platform` > Lifecycle > `verify`.
   For terminal use, run `mvn -N wrapper:wrapper` once with "Run Anything" (double Ctrl), then:

   ```powershell
   .\mvnw.cmd clean verify
   ```

5. Run `StreamServiceApplication` with the green arrow. To run from the terminal instead:

   ```powershell
   .\mvnw.cmd -pl stream-service spring-boot:run
   ```

## Check it works

| Check | Where | Expected |
| --- | --- | --- |
| Health | http://localhost:8085/actuator/health | `UP` |
| Registration | http://localhost:8761 | `STREAM-SERVICE` listed |
| Config | http://localhost:8888/stream-service/dev | two property sources |
| Keycloak | http://localhost:8180 (admin/admin) | realm `gaming` |
| RabbitMQ | http://localhost:15672 (guest/guest) | exchange `gaming.events` |

Then run the scenarios:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\smoke-test.ps1
```

Every line should say PASS.

**Chat test** (needs Node.js for the small web server):

```powershell
npx http-server tools -p 4200
```

Open http://localhost:4200/chat-test.html in two windows. Use the ID of a LIVE stream (create and start one
first). Get a token for one window:

```powershell
(Invoke-RestMethod -Method Post http://localhost:8180/realms/gaming/protocol/openid-connect/token -Body @{grant_type='password';client_id='gaming-angular';username='player1';password='password'}).access_token
```

Leave the other window's token empty: it receives messages but gets an error if it sends.

Test users `player1`, `player2`, `coach1`, `org1`, `admin1`, `visitor1`, all with password `password`.
They and the password grant are for local development only.

## Native broadcasting

A player creates a stream of type "Native", pastes a server address and a key into OBS, and viewers watch on the
site. No Twitch or YouTube account is involved.

```
OBS --RTMP 1935--> MediaMTX --WebRTC 8889 + 8189, or HLS 8887--> browser
                      |  "may this key publish?", "video arrived", "video stopped"
                      v
               STREAM-SERVICE 8085 (/internal/mediamtx, never routed by the Gateway)
```

### OBS Studio, step by step

1. On the site: New stream > "Native, on Arena Live" > Create stream. The OBS setup page opens.
2. OBS: Settings > Stream > Service **Custom...**
   - Server: `rtmp://localhost:1935/live`, or `/record` when recording is on (copy it from the page)
   - Stream Key: paste the key from the page. Leave "Use authentication" off.
3. OBS: Settings > Output > Output Mode **Advanced** > Streaming:
   - Video encoder: an H.264 one. Rate control CBR, 2500 to 6000 Kbps. Keyframe interval **1 or 2 s**.
   - **B-frames 0**: x264, set Tune to `zerolatency`; NVENC, set B-Frames to 0. With B-frames the stream still
     works, but browsers cannot take it over WebRTC and switch to HLS. With the untouched defaults of OBS (B-frames, a
     keyframe every 8 s) a viewer waited 25 seconds for the first picture in our test.
4. Press **Start Streaming**. The stream goes live on the site by itself within a few seconds.
5. To finish, press **End stream** on the site, then Stop Streaming in OBS.

The key is shown once and only its SHA-256 hash is stored. Lost it, or shown it by accident? "Generate a new key"
replaces it and disconnects whoever used the old one.

### Status, and what happens when OBS drops out

| What happens | `status` | `playback.mediaState` |
| --- | --- | --- |
| Created | CREATED | WAITING |
| Video arrives | LIVE | ONLINE |
| Video stops (crash, Wi-Fi, "Stop Streaming") | LIVE | INTERRUPTED |
| Video returns within 60 s | LIVE | ONLINE |
| No video for 60 s | ENDED, `endedAt` = the moment the video stopped | OFFLINE |
| "End stream" on the site | ENDED, and OBS is disconnected | OFFLINE |

- ENDED is final. To broadcast again, create a new stream.
- MediaMTX reports each change through a hook. Every 3 seconds STREAM-SERVICE also asks it who is publishing, so
  a lost, repeated or late hook corrects itself.
- If MediaMTX cannot be reached for more than the 60 s, live native streams end as well.
- Change the delay with `MEDIA_RECONNECT_GRACE` (for example `120s`).

### Recordings

Chosen when the stream is created. A few seconds after the stream ends, each uninterrupted stretch of video becomes
a replay of that stream. The MP4 files are in `MEDIA_REPLAY_DIR` (default `data/replays`, relative to the working
directory); PostgreSQL holds only their names. Deleting the replay deletes the file. Only the owner or an admin can
do it. What could not be imported stays in the Docker volume `recordings` for 7 days.

### Settings

| Variable | Default | Used by |
| --- | --- | --- |
| `MEDIA_INTERNAL_SECRET` | `local-media-secret` | both: it must be the same in STREAM-SERVICE and docker compose |
| `MEDIA_RTMP_URL`, `MEDIA_WEBRTC_URL`, `MEDIA_HLS_URL` | `rtmp://localhost:1935`, `http://localhost:8889`, `http://localhost:8887` | addresses given to OBS and browsers |
| `MEDIA_API_URL`, `MEDIA_PLAYBACK_URL` | `http://127.0.0.1:9997`, `http://127.0.0.1:9996` | STREAM-SERVICE only |
| `MEDIA_PUBLIC_HOST` | `127.0.0.1` | docker compose: the IP or name viewers reach for WebRTC |
| `STREAM_SERVICE_HOST` | `host.docker.internal:8085` | docker compose: how MediaMTX reaches STREAM-SERVICE |
| `MEDIA_HLS_PORT` | `8887` | docker compose. Not 8888: Config Server has it |
| `ALLOWED_ORIGINS` | `http://localhost:4200` | both: the sites allowed to play the video |

To let other computers of the same network watch, replace `localhost` by this machine's IP address in the three
`MEDIA_*_URL`, set `MEDIA_PUBLIC_HOST` to it, and add the site's address to `ALLOWED_ORIGINS`, to the Angular
environment and to the Keycloak client.

### Production requirements

- **TLS everywhere.** Keys and video travel in clear text over `rtmp://` and `http://`. Use RTMPS
  (`MTX_RTMPENCRYPTION=strict`, `MTX_RTMPSERVERKEY`, `MTX_RTMPSERVERCERT`, port 1936), and an HTTPS proxy in front of
  8889 and HLS. A site served over HTTPS cannot load HTTP video at all.
- Set a long random `MEDIA_INTERNAL_SECRET`. The `prod` profile has no default and refuses to start without one.
- Never publish 9997 and 9996, and keep `/internal/**` out of the Gateway and the public proxy.
- Open 8189 UDP and TCP to viewers. Those on very strict networks also need a TURN server, or HLS.
- Put `MEDIA_REPLAY_DIR` on a backed-up volume and watch the disk: 5 Mbps is about 2.2 GB per hour.

### Limits

- One quality for everyone: the video is not transcoded. A viewer with a slow connection cannot pick a lower one.
- The whole audience is served by one MediaMTX server.
- Run a single instance of STREAM-SERVICE when recording: the replay files are on its disk.
- H.264 and AAC, the OBS defaults, are what was tested.
- A viewer who already plays a stream when it ends is cut off; replays, like streams, are public.

## Inside the esport platform (Docker)

With Match & Tournament and Smart Training: `docker-compose.platform.yml`, used together with `docker-compose.yml`.
The script `start-all.ps1` of the Match & Tournament project starts all the projects in the right order.

| | On its own (`docker-compose.yml`) | In the platform |
| --- | --- | --- |
| Site | http://localhost:4200 (`npm start`) | http://localhost:4300 (nginx container) |
| API and chat | port 8085 | the platform's gateway: `/api/**` and `/ws` on port 4300 or 8090 |
| Keycloak realm, client | `gaming`, `gaming-angular` | `esport`, `stream-web` |
| RabbitMQ, Eureka | its own | the platform's |
| PostgreSQL, Redis, MediaMTX, replays | its own | the same ones, so streams and replays are kept |

- Do not run both at once: they share the database and several ports.
- Accounts are different in the two realms. A stream made by `player1` stays visible in the platform, but has no owner there.
- The realm `esport` calls the organization role `ORGANIZER`. It can chat, like `ORGANIZATION`.
- The platform's gateway is Spring Cloud Gateway WebFlux, which does proxy WebSockets, so the limitation above does not apply there.
- OBS settings do not change: `rtmp://localhost:1935`, key from the broadcast page.

## Switching to the team's shared infrastructure

Set these in the run configuration (Environment variables) and do not start the matching containers:

`CONFIG_SERVER_URL`, `EUREKA_URL`, `KEYCLOAK_ISSUER_URI`, `RABBITMQ_HOST`, `RABBITMQ_USERNAME`,
`RABBITMQ_PASSWORD`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `ALLOWED_ORIGINS`, `TWITCH_PARENT`.

Copy the `config-repo/stream-service*.yml` files into the team's configuration repository.
For production set `SPRING_PROFILES_ACTIVE=prod`.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| Port 8085 in use | `netstat -ano \| findstr :8085`, stop that process or set `SERVER_PORT` |
| 401 with a fresh token | The token's issuer must equal `KEYCLOAK_ISSUER_URI` exactly |
| `port is already allocated` | Another project uses it, often the match platform (4200, 5672, 15672, 8180, 8761). Stop that project first |
| OBS: "Failed to connect" | Is STREAM-SERVICE running? MediaMTX asks it about every key. Then check the key, and that the stream has not ended |
| Live, but no picture | `docker compose logs mediamtx`. "WebRTC doesn't support H264 streams with B-frames": see the OBS settings |
| Realm missing | `docker compose logs keycloak`, then `docker compose up -d --force-recreate keycloak` |
| Flyway or schema error | For local data only: `docker compose down -v` and start again |

## Small additions to the Phase 1 contract

- A hidden chat message is announced on the chat topic as `{"id":41,"deleted":true}`.
- List responses are `{items, page, size, totalElements, totalPages}`.
- `sort` accepts `recent` (default) or `viewers`.
- The queue `stream.debug.q` exists only in the dev profile.
- As designed in Phase 1, drafts (status CREATED) are publicly visible.
