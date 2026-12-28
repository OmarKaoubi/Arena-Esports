# Esport Arena – Match & Tournament

| Module | Port | Rôle |
|---|---|---|
| `keycloak` (Docker) | 8180 | Authentification (OIDC / JWT), realm `esport` importé automatiquement |
| `eureka-server` | 8761 | Service discovery |
| `api-gateway` | 8090 | Point d'entrée unique : valide le JWT, CORS, routes `/api/**` |
| `match-tournament-service` | 8081 | Tournois, matchs (machine à états), ELO, événement RabbitMQ `MatchFinished` |
| `frontend` (Angular 20) | 4200 | Interface web |
| MySQL / RabbitMQ (Docker) | 3307 / 5672 | Base `match_tournament_db` et broker |

## Comptes (realm `esport`)
| Utilisateur | Mot de passe | Rôles | Droits |
|---|---|---|---|
| `admin` | `admin` | ADMIN, ORGANIZER, PLAYER | tout |
| `organizer` | `organizer` | ORGANIZER, PLAYER | créer / gérer tournois et matchs |
| `player` | `player` | PLAYER | lecture seule |

Console Keycloak : http://localhost:8180 (admin / admin). L'inscription de nouveaux joueurs est activée (rôle PLAYER par défaut).

## Démarrage (dans cet ordre)
```bash
docker compose up -d                                   # MySQL, RabbitMQ, Keycloak
(cd eureka-server && ./mvnw spring-boot:run)
(cd match-tournament-service && ./mvnw spring-boot:run)
(cd api-gateway && ./mvnw spring-boot:run)
(cd frontend && npm install && npm start)              # http://localhost:4200
./scripts/seed.sh                                      # (optionnel) données d'exemple
```
Ouvre http://localhost:4200 : tu es redirigé vers la page de connexion Keycloak.
Attends ~30 s après le démarrage pour que la gateway voie le service dans Eureka.

## API (via la gateway, JWT obligatoire : `Authorization: Bearer <token>`)
- Lecture (tout utilisateur connecté) : `GET /api/tournaments?status=&q=&page=&size=`, `GET /api/matches?tournamentId=&status=&page=&size=`, `GET /api/ratings?gameId=&limit=`, `GET /api/stats`
- Écriture (ORGANIZER / ADMIN) : `POST /api/tournaments`, `PUT /api/tournaments/{id}/open|finish|cancel`, `POST /api/matches`, `PUT /api/matches/{id}/start|finish|cancel`
- Les listes paginées renvoient `{content, page, size, totalElements, totalPages}`.

Token de test :
```bash
curl -s -d "client_id=esport-web&grant_type=password&username=organizer&password=organizer" \
  http://localhost:8180/realms/esport/protocol/openid-connect/token
```

## Variables d'environnement
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `RABBIT_HOST`, `RABBIT_USERNAME`, `RABBIT_PASSWORD`, `EUREKA_URL`, `KEYCLOAK_ISSUER`, `CORS_ORIGINS` (gateway).

## Base de données existante
La colonne `player_ratings.version` est créée `NOT NULL DEFAULT 0` : `ddl-auto=update` migre une base existante sans la recréer.

## Tests
`cd match-tournament-service && ./mvnw test` : ELO + scénario API complet (tokens JWT signés, 401/403, pagination, états des matchs) sur H2.
