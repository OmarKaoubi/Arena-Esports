# STREAM-SERVICE (Phase 2: backend)

Java 17, Spring Boot 4.1.4, Spring Cloud 2025.1.6, port 8085.

> **Not yet compiled or run.** This code was written where Maven Central was blocked. Treat step 3 as the
> first real build and report any error with its full message.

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
| `infra/` | Keycloak realm, gateway route snippet |
| `tools/` | Smoke test and chat test page |

Inside `stream-service/src/main/java/com/gaming/stream`, in the order the service was built:

1. `enums`, `entity`, `repository` and `db/migration`: the four tables of Phase 1. Entity `StreamSession` maps table `stream`.
2. `dto`, `exception`: request and response shapes, errors as ProblemDetail.
3. `security`: validates the JWT and maps `realm_access.roles`.
4. `service`: rules (ownership, status flow, URL allowlist, spam, viewer presence).
5. `controller`: the REST endpoints.
6. `messaging`: the event is saved with the status change, then a relay publishes it.
7. `websocket`: STOMP chat, token on CONNECT, session closed when the token expires.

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
| Realm missing | `docker compose logs keycloak`, then `docker compose up -d --force-recreate keycloak` |
| Flyway or schema error | For local data only: `docker compose down -v` and start again |

## Small additions to the Phase 1 contract

- A hidden chat message is announced on the chat topic as `{"id":41,"deleted":true}`.
- List responses are `{items, page, size, totalElements, totalPages}`.
- `sort` accepts `recent` (default) or `viewers`.
- The queue `stream.debug.q` exists only in the dev profile.
- As designed in Phase 1, drafts (status CREATED) are publicly visible.
