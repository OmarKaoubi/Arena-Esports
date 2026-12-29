# Plan de soutenance - Validation 2 (30 min par équipe)

Avant de commencer : `docker compose up --build` terminé, Eureka (8761) et Keycloak (8180) ouverts, frontend sur 4200,
`ESPORT_SECURITY_ENABLED=true` et `"securityEnabled": true` dans `Frontend/recruitment-ui/public/config.json`.

## 1. Présentation (5 min)
- Sujet : plateforme e-sport en microservices, mon microservice : **Recruitment** (offres + candidatures).
- Architecture finale : `Documentation/Diagrams/architecture.png`.
- Écarts avec la validation 1 : pas de player-service, sécurité activable, partenaires = match-tournament + coaching.

## 2. Démonstration (15 min) - ordre conseillé
1. **Eureka** : API-GATEWAY, RECRUITMENT-SERVICE, MATCH-TOURNAMENT-SERVICE en UP.
2. **Frontend + Keycloak** : connexion `orga1` (RECRUITER) → dashboard, créer une offre avec un `tournamentId` valide.
3. **Synchrone (Feign)** : page Activité → « Autour d'une offre » : choisir une offre (tournoi et coaching : une carte par service, « Ne répond pas » si arrêté) ; tournoi inexistant → 404.
4. **Asynchrone (RabbitMQ)** : la création de l'offre apparaît dans le journal (`opening.published`), puis acceptation d'une candidature (`offer.accepted`) et événements reçus des partenaires (`coaching.*`, `match.finished`) ; console RabbitMQ `esport.events`.
5. **401 / 403** (Postman, dossier 2) : sans jeton → 401 ; jeton `joueur1` (PLAYER) sur `POST /api/openings` → 403 ; `orga1` → 201.
   Dans le frontend : se connecter avec `joueur1` et tenter « Ajouter une offre » → message 403.
6. **Swagger via la Gateway** : `http://localhost:8095/recruitment-service/swagger-ui/index.html` → Authorize → tester un endpoint.
7. **Panne** : `docker stop` de match-tournament-service → créer une offre avec tournoi = 503 propre ; `ecosystem` = `"available": false`, le service Recruitment reste vivant.

## 3. Questions individuelles (2 min) - à savoir expliquer
- `@FeignClient(name = "match-tournament-service")` dans `client/MatchTournamentClient`, `@EnableFeignClients` sur la classe principale, résolution par Eureka (pas d'URL).
- Gestion d'erreur : `PartnerService` (404 / 400 / 503, tolérance aux pannes) et `GlobalExceptionHandler` (Problem Details).
- Rôles : `SecurityConfig` de la Gateway (`realm_access.roles` → `ROLE_*`, `hasRole`).
- Docker : un Dockerfile par service, un `docker-compose.yml` (réseau `esport-net`, `depends_on` + healthchecks, variables d'environnement).
- RabbitMQ : exchange topic `esport.events`, `RecruitmentEventPublisher` (après commit), `MatchFinishedListener`.
