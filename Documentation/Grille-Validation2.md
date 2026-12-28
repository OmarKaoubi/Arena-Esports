# Correspondance avec la grille de Validation 2 (où montrer chaque critère)

## Travail individuel (9 pts)
| # | Critère | Preuve / démo |
|---|---|---|
| 1 | Microservice (1) | Dans Eureka (`recruitment-service` UP) ; appelé via la Gateway avec jeton ; CRUD des offres et candidatures ; règles métier (Elo minimum, doublons, fermeture) ; erreurs Problem Details ; base MySQL `recruitment_db` ; Docker : `docker-compose.yml` |
| 2 | Documentation (1) | Swagger via la Gateway : `http://localhost:8095/recruitment-service/swagger-ui/index.html` (endpoints, schémas, codes, bouton Authorize) |
| 3 | Git (1) | Commits réguliers et explicites sur une branche personnelle + pull request ; tag `v2.0` |
| 4 | Questions (4) | Voir `Documentation/Presentation/plan-soutenance.md` (Eureka, Gateway, Keycloak, OpenFeign, Docker) |
| 5 | Valeur ajoutée (2) | GitHub Actions (`.github/workflows/ci.yml`) + Prometheus/Grafana (`docker-compose.monitoring.yml`) |

## Travail d'équipe (11 pts)
| # | Critère | Preuve / démo |
|---|---|---|
| 6 | Spring Cloud (2) | Eureka (8761) liste les services ; la Gateway route par `lb://` (`/recruitment-service/**`, `/coaching-service/**`, `/match-tournament-service/**`) |
| 7 | Keycloak (1,5) | Realm `esport`, clients `gateway` et `esport-front`, rôles RECRUITER/PLAYER/ORGANIZER/COACH ; **401** sans jeton, **403** avec `joueur1` sur `POST /openings` ; realm exporté (`keycloak/esport-realm.json`) |
| 8 | Communication (3) | Synchrone : OpenFeign vers Coaching et Tournoi (`/api/openings/{id}/ecosystem`, tournoi validé à la création d'offre, Elo à la candidature), gestion de l'indisponibilité. Asynchrone : RabbitMQ (`offer.accepted` vers Coaching, `coaching.*` et `match.finished` reçus) visible dans la page Communications et `GET /api/events` |
| 9 | Docker (2) | `docker compose up --build` : MySQL, RabbitMQ, Keycloak, Eureka, Gateway, Recruitment, frontend ; réseau `esport-net`, variables d'environnement, `depends_on`/healthchecks ; overlays partenaires et monitoring |
| 10 | MS partagé (1,5) | Service de l'équipe utilisant une technologie avancée (ex. Config Server de la plateforme de Yosr) : à présenter par l'équipe |
| 11 | Frontend et démo (1) | Angular : connexion Keycloak, API via la Gateway, page Communications (sync + async), scénario offre -> candidature -> acceptation -> événement |
