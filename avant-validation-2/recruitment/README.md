# microservicerecruitementyasmine — E-Sport Platform, microservice Recrutement

Microservice **Recruitment** de la plateforme e-sport (module AWD, 5SIM1 ESPRIT, Yasmine TonNom).
Les organisations publient des offres de recrutement, les joueurs y postulent.
Seule la **Gateway** est sécurisée : elle valide le jeton JWT émis par **Keycloak** et contrôle le **rôle** (401 / 403).

## Avec la plateforme complète (Match & Tournament, Stream, Smart Training, Coaching, Boutique)

`..\match tournoi\start-all.ps1` démarre tout ; le site est sur http://localhost:4600. Ajouter `-Build` après une modification du code.
`docker-compose.platform.yml` s'utilise **seul**, sans `docker-compose.yml`, et jamais en même temps que lui.

| | Seul (`docker-compose.yml`) | Dans la plateforme (`docker-compose.platform.yml`) |
|---|---|---|
| Site / API | 4200 / gateway 8095, `/recruitment-service/api/**` | 4600 / gateway commune 8090, `/api/openings`, `/api/applications`, `/api/recruitment/events`, `/api/recruitment/stats` |
| Keycloak, Eureka, RabbitMQ | ceux de ce dépôt | ceux de Match & Tournament (realm `esport`, client `recruitment-web`) |
| Exchange RabbitMQ | `esport.events` | `gaming.events` |
| Base | MySQL 3310 | MySQL local 3307, `recruitment_db` |
| Sécurité | interrupteur de la Gateway | toujours active, dans la gateway **et** dans le service (profil `platform`) |
| Elo | `match-tournament-service` | `rating-service` |

- L'auteur d'une offre (ou un ADMIN) est seul à la modifier et à traiter ses candidatures ; un joueur ne voit et ne retire que les siennes ; personne ne postule à sa propre offre.
- La page **Activité** (ancienne page Communications) raconte ces échanges en français courant ; dans la plateforme, elle est réservée à l'ADMIN. Les résultats des joueurs sont dans **Candidatures**.
- Le joueur est celui du jeton : postuler pour quelqu'un d'autre est refusé (403). Le journal des événements est réservé à l'ADMIN.
- Réglages : `Backend/recruitment-service/src/main/resources/application-platform.properties` et `Frontend/recruitment-ui/config.platform.json`.

Changements qui valent aussi dans le mode seul :
- `playerId` est un texte (identifiant Keycloak) et non plus un nombre. Une base `recruitment_db` créée avant garde ses colonnes numériques : la recréer.
- `match.finished` n'est compté qu'une fois par match, et un message illisible va dans `recruitment.dlq`.
- Les événements des autres services étaient rejetés à la lecture (leur classe Java est inconnue ici) : le journal les lit maintenant tels quels.

## Architecture

| Projet | Port | Nom Eureka | Rôle |
|---|---|---|---|
| Keycloak (Docker) | 8180 | – | Authentification (realm `esport`) |
| eureka-server | 8761 | – | Annuaire des services |
| api-gateway | 8095 | API-GATEWAY | Point d'entrée unique, sécurisé (JWT) |
| recruitment-service (MySQL `recruitment_db`) | 8083 | RECRUITMENT-SERVICE | Offres + candidatures, **clients Feign**, **producteur + consommateur RabbitMQ** |
| recruitment-ui (Angular + nginx) | 4200 | – | Interface : offres, candidatures, page **Activité** |
| MySQL / RabbitMQ (Docker) | 3310 / 5673 + 15673 | – | Base de données / messagerie |

Les deux microservices partenaires (**match-tournament et coaching**) ne sont pas dans
ce dépôt : ce sont ceux des collègues. `recruitment-service` les joint **uniquement par leur nom Eureka** (synchrone, OpenFeign)
ou par **l'exchange RabbitMQ `esport.events`** (asynchrone). Il n'y a aucune dépendance à `player-service`.
Contrat détaillé à partager avec les collègues : `Documentation/Integration-Contract.md`.

## Communications du microservice Recruitment

### Synchrone (OpenFeign, par nom Eureka, sans URL ni port)

| Partenaire (nom Eureka) | Appel | Usage | Service arrêté |
|---|---|---|---|
| `match-tournament-service` | `GET /api/tournaments/{id}` | valider le `tournamentId` d'une offre | 404 inconnu, 400 autre jeu, **503** arrêté |
| `match-tournament-service` | `GET /api/ratings/players/{id}?gameId=` | Elo avant candidature | 409 si Elo trop bas ; arrêté : la candidature passe (`recruitment.sync.strict=false`) |
| `coaching-service` | `GET /api/coaching/offers` + `GET /api/coaching/coaches/{coachId}/slots` | offres de coaching du jeu de l'offre (filtre fait côté Recruitment) et créneaux libres | `"available": false` |

`GET /api/openings/{id}/ecosystem` interroge les deux services d'un coup (clés `tournament` et `coaching`) ;
un service arrêté n'échoue jamais l'appel.

Code : `client/*Client.java` (interfaces Feign), `service/PartnerService.java` (règles + tolérance aux pannes).
`coaching-service` suit le **code réel** de Yosr (voir `Documentation/Integration-Contract.md`). Coaching appelle aussi
Recruitment : `GET /api/applications?playerId=` (réduction de 20 % si le joueur a une candidature `ACCEPTED`).
`match-tournament-service` suit aussi son code réel (voir le contrat). Il exige un JWT : Recruitment recopie l'en-tête `Authorization` dans ses appels Feign.

### Asynchrone (RabbitMQ, exchange `esport.events`, type topic)

Recruitment **publie** (après le commit de la transaction) :

| Routing key | Déclencheur | Contenu principal | Consommateur typique |
|---|---|---|---|
| `opening.published` | création d'une offre | openingId, organizationId, gameId, tournamentId, title, minElo… | coaching, match-tournament |
| `opening.closed` | fermeture d'une offre | openingId, organizationId, gameId | coaching |
| `application.submitted` | un joueur postule | applicationId, openingId, playerId, gameId | coaching |
| `offer.accepted` | candidature acceptée | applicationId, openingId, organizationId, gameId, playerId | coaching (**consommé**, file `coaching.offer-accepted`), match-tournament |

Recruitment **consomme** :

| Routing key | Publié par | Effet |
|---|---|---|
| `match.finished` (exchange `esport.exchange`, celui de Tournoi) | `match-tournament-service` | met à jour les stats du joueur (`GET /api/stats/players/{playerId}?gameId=`) |
| `coaching.booked`, `.confirmed`, `.completed`, `.cancelled` | `coaching-service` | enregistré dans le journal des événements (page Activité, `GET /api/events`) |

Pour qu'un autre service reçoive un événement, il déclare **sa propre file** et la lie à l'exchange, par exemple :

```java
@Bean Queue coachingOfferQueue() { return new Queue("coaching.offer-accepted.queue", true); }
@Bean Binding coachingOfferBinding(Queue coachingOfferQueue, TopicExchange esportExchange) {
    return BindingBuilder.bind(coachingOfferQueue).to(esportExchange).with("offer.accepted");
}
```

La file `recruitment.events.audit.queue` reçoit tout ce que Recruitment publie et un listener la consomme aussitôt :
les événements s'affichent dans la page **Activité** du frontend, dans l'API `GET /api/events`
et dans les logs `[async] ...` d'IntelliJ (la file reste donc vide dans la console RabbitMQ ; le graphique
« Message rates » de l'exchange `esport.events` montre le trafic).
Les messages reçus peuvent être livrés plus d'une fois (at-least-once) : `match.finished` est compté une seule fois par `matchId`.

Code : `config/RabbitConfig.java`, `messaging/RecruitmentEventPublisher.java`, `messaging/MatchFinishedListener.java`, `messaging/CoachingEventsListener.java`.

## Sécurité activable (avec ou sans Keycloak) et rôles

Un seul interrupteur dans `Backend/api-gateway/src/main/resources/application.properties` :

| `esport.security.enabled` | Comportement de la Gateway (8095) |
|---|---|
| `false` (défaut) | API libres : aucun token, Keycloak non nécessaire |
| `true` | JWT Keycloak obligatoire : **401** sans jeton valide, **403** si le rôle ne suffit pas |

Avec Docker : `ESPORT_SECURITY_ENABLED=true docker compose up --build` (PowerShell : `$env:ESPORT_SECURITY_ENABLED="true"; docker compose up --build`).
Dans IntelliJ : mettre `true` dans le fichier et redémarrer `ApiGatewayApplication` (Keycloak doit tourner : `docker compose up -d keycloak`).
`recruitment-service` (8083) n'est jamais protégé directement : seule la Gateway l'est.

### Rôles du realm `esport` et droits (mode sécurisé)

| Appel via la Gateway | RECRUITER | PLAYER |
|---|---|---|
| `GET /recruitment-service/api/**` (offres, candidatures, événements, stats) | ✅ | ✅ |
| `POST /recruitment-service/api/applications` (postuler), `PUT .../applications/{id}/withdraw` | ✅ | ✅ |
| `POST / PUT / DELETE /recruitment-service/api/openings/**` (créer, modifier, fermer, supprimer une offre) | ✅ | ❌ 403 |
| `PUT .../applications/{id}/accept`, `.../reject`, `DELETE .../applications/{id}` | ✅ | ❌ 403 |
| Swagger UI et `/v3/api-docs` | public | public |

Comptes de test (importés avec le realm) : `orga1 / orga1` (RECRUITER + ORGANIZER), `joueur1 / joueur1` (PLAYER), `coach1 / coach1` (COACH).
Code : `Backend/api-gateway/.../SecurityConfig.java` (les rôles viennent du claim `realm_access.roles` du JWT).

### Realm déjà importé (ancien conteneur Keycloak)

L'import de `keycloak/esport-realm.json` ne se fait qu'au **premier démarrage**. Si ton Keycloak existe déjà :
console `http://localhost:8180/admin` (admin / admin), realm **esport** :
1. **Users** → `joueur1` existe avec le rôle `PLAYER` (sinon le créer, onglet *Role mapping*).
2. **Clients → esport-front → Settings → Capability config → Direct access grants : ON** (pour obtenir des jetons de test dans Postman).
3. **Clients → gateway → Service account roles → Assign role → `RECRUITER`** (pour garder les anciens tests avec le jeton `client_credentials`).

(Alternative : `docker compose down -v` puis `docker compose up --build` réimporte tout, mais efface aussi les données MySQL.)

## Frontend (Angular)

`Frontend/recruitment-ui` : tableau de bord, offres, candidatures et page **Activité**
(appels synchrones Feign vers les autres services + événements asynchrones RabbitMQ).

- Développement : `cd Frontend/recruitment-ui && npm ci && npm start` → `http://localhost:4200`
- Sécurité : `public/config.json` → `"securityEnabled": false` (libre) ou `true` (connexion Keycloak, utilisateur `orga1`).
  À garder aligné sur `esport.security.enabled` de la Gateway. Avec Docker, relancer `docker compose up --build` après modification.
- La Gateway autorise le CORS de `http://localhost:4200`.

## Lancement avec Docker

```
docker compose up --build
```

| Interface | URL | Identifiants |
|---|---|---|
| Frontend | `http://localhost:4200` | `orga1 / orga1` ou `joueur1 / joueur1` (mode sécurisé) |
| Gateway | `http://localhost:8095` | jeton Keycloak (Bearer) |
| **Swagger UI via la Gateway** | `http://localhost:8095/recruitment-service/swagger-ui/index.html` | bouton **Authorize** : coller le jeton |
| Keycloak | `http://localhost:8180` | admin / admin |
| Eureka | `http://localhost:8761` | – |
| RabbitMQ | `http://localhost:15673` | guest / guest |

Le realm `esport` (clients `gateway` et `esport-front`, rôles `RECRUITER`, `PLAYER`, `ORGANIZER`, `COACH`, utilisateurs `orga1`,
`joueur1` et `coach1`) est importé automatiquement depuis `keycloak/esport-realm.json` (copie dans `Documentation/Keycloak/`).

| Utilisateur | Mot de passe | Rôles | Usage |
|---|---|---|---|
| `orga1` | `orga1` | `RECRUITER`, `ORGANIZER` | gérer les offres (Recruitment) et créer un tournoi (Tournoi) |
| `joueur1` | `joueur1` | `PLAYER` | postuler ; reçoit 403 sur la création d'offres |
| `coach1` | `coach1` | `COACH` | créer offres et créneaux de coaching (Coaching) |

### Avec les vrais microservices des collègues (Coaching et Tournoi)

Leur code n'est pas modifié : Docker le construit depuis leurs dossiers. Dézipper leurs archives à côté de ce projet
(`../Arena-Esports-yosr-platform/...` et `../Arena-Esports-match_tournoi/...`, sinon définir `COACHING_PATH` et `TOURNAMENT_PATH`), puis :

```
docker compose -f docker-compose.yml -f docker-compose.partners.yml up --build
```

Même réseau Docker `esport-net`, même Eureka, même RabbitMQ. Coaching tourne sans Config Server (ses réglages sont donnés par variables
d'environnement). En mode sécurisé, le jeton de l'utilisateur est transmis à Tournoi par Recruitment.

### Valeur ajoutée (Validation 2)

| Valeur ajoutée | Où |
|---|---|
| CI/CD GitHub Actions (build + tests backend, build frontend, build Docker) | `.github/workflows/ci.yml` |
| Monitoring Prometheus + Grafana | `docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up --build` : Prometheus `http://localhost:9090`, Grafana `http://localhost:3000` (admin / admin), dashboard « Recruitment service » provisionné |
| Tolérance aux pannes | un partenaire arrêté ne fait pas échouer `/ecosystem` ; RabbitMQ indisponible n'annule pas l'opération métier |

Les trois fichiers (`docker-compose.yml`, `.partners.yml`, `.monitoring.yml`) se combinent avec plusieurs `-f`.

## Lancement sans Docker (IntelliJ)

1. MySQL (XAMPP, port 3306), RabbitMQ et Keycloak : `docker compose up -d mysql rabbitmq keycloak`
   (puis adapter les ports dans `application.properties` : MySQL 3310, RabbitMQ 5673) **ou** installations locales.
2. `EurekaServerApplication`
3. `RecruitmentServiceApplication`
4. `ApiGatewayApplication`

## Routes de la Gateway

Routage dynamique par Eureka (`lb://<nom-du-service>`) : `/<nom-du-service>/**`.

| URL via Gateway (8095) | Microservice |
|---|---|
| `/recruitment-service/api/openings/**` | recruitment-service |
| `/recruitment-service/api/applications/**` | recruitment-service |
| `/recruitment-service/api/events`, `/api/stats/**` | recruitment-service |
| `/recruitment-service/swagger-ui/index.html`, `/recruitment-service/v3/api-docs` | documentation OpenAPI |
| `/match-tournament-service/**`, `/coaching-service/**` | services des collègues (dès qu'ils sont dans Eureka) |

## Documentation OpenAPI (Swagger)

`http://localhost:8095/recruitment-service/swagger-ui/index.html` : endpoints, schémas, codes de retour (400/401/403/404/409/503)
et schéma de sécurité **bearer**. Obtenir un jeton (PowerShell) puis le coller dans **Authorize** :

```
(Invoke-RestMethod -Method Post -Uri http://localhost:8180/realms/esport/protocol/openid-connect/token -Body @{grant_type='password';client_id='esport-front';username='orga1';password='orga1'}).access_token | Set-Clipboard
```

Les erreurs sont renvoyées au format **Problem Details** (RFC 9457, `application/problem+json`).

## Tests

- **IntelliJ HTTP Client** : `Backend/recruitment-service/recruitment.http` → **Run all requests in file**.
  Token Keycloak, 401 sans token, CRUD des offres et candidatures, joueur inexistant (Feign) → 404,
  événement `offer.accepted` publié (RabbitMQ).
  Les requêtes 17-19 (tournoi, ecosystem, stats) demandent `match-tournament-service` lancé et enregistré dans Eureka.
- **Simuler les partenaires sans leurs services** (démo asynchrone entrante) : console RabbitMQ `http://localhost:15673`
  (guest / guest) → **Exchanges** → `esport.events` → **Publish message** → *Routing key* `coaching.booked`
  (pour `match.finished`, utilise l'exchange `esport.exchange`) et un *Payload* JSON, puis **Publish**.
  L'événement apparaît dans la page **Activité** et dans `GET /api/events`. Les mêmes requêtes sont dans le dossier
  « 6 - Simuler les partenaires » de la collection Postman.
- **Collection Postman** : `Documentation/Postman/Recruitment-Validation2.postman_collection.json` (jetons orga1 / joueur1,
  401 sans jeton, 403 avec PLAYER, CRUD, communications). Mode sécurisé requis (`esport.security.enabled=true`).
- **CI** : `.github/workflows/ci.yml` (GitHub Actions) compile et teste les 3 services Spring et le frontend à chaque push.
- **Test d'intégration** : `RecruitmentFlowTest` (H2 en mémoire, clients Feign simulés, listener `match.finished`).
- **Démonstration** : frontend `http://localhost:4200` → page **Activité** (synchrone : encadré « Autour d'une offre », ancien bouton « Interroger les
  services » ; asynchrone : journal des événements RabbitMQ, mis à jour toutes les 5 s).

## Structure

```
Backend/        eureka-server, api-gateway, recruitment-service
Frontend/       recruitment-ui (Angular)
keycloak/       esport-realm.json (import automatique)
Documentation/  Diagrams (architecture + séquences), Postman, Keycloak (export du realm), Presentation (plan de soutenance), Integration-Contract.md (contrat avec les 2 partenaires)
.github/        workflows/ci.yml
docker-compose.yml
docker-compose.partners.yml   (ajoute les vrais coaching-service et match-tournament-service)
docker-compose.monitoring.yml (Prometheus + Grafana)
monitoring/                   (prometheus.yml, provisioning et dashboard Grafana)
```

## Écarts par rapport à la conception de la validation 1

- `player-service` n'existe pas : plus d'appel Feign vers lui (identifiant joueur fourni par la candidature).
- Communication avec 2 partenaires, sur leur code réel : coaching (Yosr) et match-tournament.
- Sécurité activable (`esport.security.enabled`) pour pouvoir tester l'API librement ; rôles contrôlés à la Gateway.
