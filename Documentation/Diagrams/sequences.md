# Diagrammes de séquence des scénarios démontrés

Les diagrammes sont en Mermaid : GitHub et IntelliJ (plugin Mermaid) les affichent directement.

## 1. Connexion Keycloak et consultation des offres (rôle PLAYER ou RECRUITER)

```mermaid
sequenceDiagram
    actor U as Utilisateur (orga1 / joueur1)
    participant F as Frontend Angular :4200
    participant K as Keycloak :8180
    participant G as API Gateway :8095
    participant R as recruitment-service :8083
    participant D as MySQL recruitment_db

    U->>F: ouvre http://localhost:4200
    F->>K: redirection login (client esport-front, PKCE)
    K-->>F: jeton JWT (realm_access.roles = RECRUITER ou PLAYER)
    F->>G: GET /recruitment-service/api/openings + Bearer JWT
    G->>K: clés publiques JWKS (mise en cache)
    G->>G: signature OK, expiration OK, rôle OK
    G->>R: lb://recruitment-service (résolu via Eureka)
    R->>D: SELECT offres
    D-->>R: offres
    R-->>G: 200 JSON
    G-->>F: 200 JSON
```

## 2. Sécurité : 401 sans jeton, 403 avec un mauvais rôle

```mermaid
sequenceDiagram
    participant C as Client (Postman / Frontend)
    participant G as API Gateway
    participant R as recruitment-service

    C->>G: POST /recruitment-service/api/openings (sans jeton)
    G-->>C: 401 Unauthorized (jamais transmis au service)

    C->>G: POST /recruitment-service/api/openings + JWT de joueur1 (rôle PLAYER)
    G->>G: jeton valide mais rôle RECRUITER requis
    G-->>C: 403 Forbidden (jamais transmis au service)

    C->>G: POST /recruitment-service/api/openings + JWT de orga1 (rôle RECRUITER)
    G->>R: transmet la requête
    R-->>G: 201 Created
    G-->>C: 201 Created
```

## 3. Création d'une offre avec tournoi : synchrone (Feign) puis asynchrone (RabbitMQ)

```mermaid
sequenceDiagram
    actor O as orga1 (RECRUITER)
    participant G as API Gateway
    participant R as recruitment-service
    participant E as Eureka
    participant M as match-tournament-service
    participant Q as RabbitMQ esport.events
    participant A as AuditListener (recruitment)

    O->>G: POST /recruitment-service/api/openings {tournamentId: 2, gameId: 1, ...}
    G->>R: requête transmise
    R->>E: résout match-tournament-service (OpenFeign, par nom)
    E-->>R: instance(s)
    R->>M: GET /api/tournaments/2
    alt tournoi trouvé et même jeu
        M-->>R: 200 tournoi
        R->>R: enregistre l'offre (transaction)
        R-)Q: publie opening.published (après commit)
        Q-)A: opening.published
        A->>A: journal "[async]" + GET /api/events
        R-->>G: 201 Created
    else tournoi inconnu
        M-->>R: 404
        R-->>G: 404 Problem Details
    else service arrêté (fail-fast, timeout)
        R-->>G: 503 "match-tournament-service is unavailable"
    end
    G-->>O: réponse
```

## 4. Candidature d'un joueur et acceptation (événements et vérification d'Elo)

```mermaid
sequenceDiagram
    actor P as joueur1 (PLAYER)
    actor O as orga1 (RECRUITER)
    participant R as recruitment-service
    participant M as match-tournament-service
    participant Q as RabbitMQ

    P->>R: POST /api/applications {openingId, playerId} (via Gateway)
    R->>M: GET /api/ratings/players/{id}?gameId=
    alt Elo suffisant ou classement inconnu
        M-->>R: 200 / 404
        R-)Q: application.submitted
        R-->>P: 201 Created
    else Elo < minElo
        R-->>P: 409 Conflict
    end
    O->>R: PUT /api/applications/{id}/accept (via Gateway, rôle RECRUITER)
    R-)Q: offer.accepted
    R-->>O: 200
```

## 5. Événement reçu : match.finished met à jour les statistiques

```mermaid
sequenceDiagram
    participant M as match-tournament-service
    participant Q as RabbitMQ esport.events
    participant L as MatchFinishedListener (recruitment)
    participant D as MySQL (PlayerStats)
    actor U as Utilisateur

    M-)Q: match.finished {matchId, playerId, gameId, won, ...}
    Q-)L: match.finished
    L->>D: met à jour PlayerStats
    U->>L: GET /api/stats/players/{id}?gameId= (via Gateway)
    L-->>U: statistiques du joueur
```

## 6. Écosystème d'une offre : appels synchrones vers les 2 partenaires, avec panne tolérée

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant R as recruitment-service
    participant E as Eureka
    participant M as match-tournament-service
    participant C as coaching-service

    U->>R: GET /api/openings/{id}/ecosystem (via Gateway)
    R->>E: résout match-tournament-service et coaching-service
    R->>M: GET /api/tournaments/{tournamentId}
    M-->>R: tournoi
    R->>C: GET /api/coaching/offers (+ /coaches/{id}/slots)
    C--xR: service arrêté (timeout / aucune instance)
    R-->>U: 200 {tournament: disponible, coaching: "available": false}
```

## 7. Acceptation d'une candidature : un événement, une réaction du coaching

```mermaid
sequenceDiagram
    actor O as orga1 (RECRUITER)
    participant R as recruitment-service
    participant Q as RabbitMQ esport.events
    participant C as coaching-service

    O->>R: PUT /api/applications/{id}/accept
    R-)Q: offer.accepted {applicationId, openingId, gameId, playerId}
    Q-)C: offer.accepted (copie locale des membres d'organisation)
    C-)Q: coaching.booked (quand un joueur réserve)
    Q-)R: coaching.* (CoachingEventsListener)
    R->>R: journal des événements (page Communications, GET /api/events)
```
