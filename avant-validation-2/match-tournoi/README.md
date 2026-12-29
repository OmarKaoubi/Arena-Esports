# NexusPlay – Match & Tournament

| Module | Port | Rôle |
|---|---|---|
| `keycloak` (Docker) | 8180 | Comptes utilisateurs (OIDC / JWT), realm `esport` importé automatiquement |
| `eureka-server` | 8761 | Service discovery |
| `api-gateway` | 8090 | Point d'entrée unique : valide le JWT, CORS, routes `/api/**` |
| `match-tournament-service` | 8081 | Joueurs, inscriptions, tournois, bracket, matchs. Publie `MatchFinished` via une **outbox transactionnelle** |
| `rating-service` | 8082 | Classement ELO : consomme `MatchFinished` (RabbitMQ, idempotent, DLQ) et expose `/api/ratings` |
| `frontend` (Angular 20) | 4200 | Interface web |
| MySQL / RabbitMQ | 3307 / 5672 | Une base par service (`esport_match_db`, `esport_rating_db`, créées par `docker/mysql-init.sql`) et le broker |

## Architecture
```
Angular ──► api-gateway (JWT, CORS, retry, circuit breaker) ──► match-tournament-service ──► esport_match_db
                │                                                   │  (même transaction : match + ligne outbox)
                │                                                   ▼
                └────────────────────────────────────────────► rating-service ◄── RabbitMQ ◄── relais outbox
                                                                    │                (esport.exchange / match.finished)
                                                                    ▼
                                                              esport_rating_db      échecs ──► rating.match-finished.dlq
```
- **Outbox transactionnelle** : terminer un match écrit l'événement dans `outbox_events` *dans la même transaction*. Un relais le publie
  (avec confirmation du broker) ; si RabbitMQ est en panne, rien n'est perdu : les messages partent au retour du broker.
- **Idempotence** : `rating-service` mémorise les matchs traités (`processed_matches`) ; un doublon de livraison est ignoré.
- **Erreurs** : le consommateur réessaie (4 tentatives, backoff exponentiel) puis envoie le message dans la DLQ `rating.match-finished.dlq`.
- **Résilience** : la gateway fait un *retry* des GET (502/503) et coupe le circuit d'un service en panne (réponse 503 claire).
  `match-tournament-service` appelle `rating-service` (seeding du bracket, profil) avec timeout, retry et disjoncteur ; en cas de panne
  le profil s'affiche sans notes et le seeding retombe sur 1000 pour tous.
- **Schéma géré par Flyway** (`db/migration`), `ddl-auto=none` : plus de `update` automatique d'Hibernate.

## Les joueurs sont de vraies personnes
Un joueur = un **compte Keycloak**. À sa première connexion, son profil (nom, pseudo) est créé automatiquement dans le service
(`GET /api/me`). Chacun s'inscrit **lui-même** aux tournois ouverts ; l'ELO et l'historique sont attachés à son compte.
L'inscription de nouveaux comptes est activée sur la page de connexion (rôle `PLAYER` par défaut).

## Rôles
| Rôle | Peut faire |
|---|---|
| **VISITOR** (non connecté) | **Consulter** (lecture seule) tournois, matchs, classement ELO, joueurs et statistiques. Ni inscription, ni profil `/api/me`, ni écriture : il est invité à se connecter ou à créer un compte |
| **PLAYER** | Tout ce que fait le visiteur + voir tournois, matchs, classement, profils ; **s'inscrire / se désinscrire** d'un tournoi ouvert ; consulter son profil et ses matchs |
| **ORGANIZER** | + créer / ouvrir / clôturer / annuler un tournoi ; **inscrire ou retirer un joueur** ; **générer le bracket** et le tour suivant ; créer, lancer, terminer, annuler un match |
| **ADMIN** | + **supprimer** un tournoi ou un match non terminé ; **gérer les comptes** (page « Utilisateurs ») : bloquer, débloquer, supprimer |

Tous les rôles (PLAYER, ORGANIZER, ADMIN) peuvent **modifier leur profil** (nom affiché, bio) : page de leur profil, bouton « Modifier mon profil » (`PUT /api/me`).

**Mot de passe** : chaque utilisateur connecté le change lui-même (🔑 dans la barre latérale ou sur son profil). C'est Keycloak qui gère l'opération (ressaisie du mot de passe actuel, puis nouveau mot de passe + confirmation, retour sur la page d'origine) : le mot de passe ne passe jamais par notre API. « Mot de passe oublié » est aussi disponible sur la page de connexion.

**Avatars** : chaque joueur a par défaut l'une des 24 images de `frontend/public/avatars` (tirée de son identifiant ; régénérables avec `python scripts/gen_avatars.py`). Il peut en choisir une autre ou **téléverser sa photo** (PNG / JPEG / WebP, recadrée en 256 px côté navigateur, 300 Ko max, type vérifié côté serveur) dans « Modifier mon profil ». Un compte supprimé perd son image.

### Gestion des comptes (admin)
- **Bloquer** : le compte est désactivé dans Keycloak, ses sessions sont coupées, et un jeton encore valide est refusé (403) par le service (cache de statut de 15 s). **Débloquer** rétablit l'accès.
- **Supprimer** : le compte Keycloak est supprimé et le profil est **anonymisé** (« Joueur supprimé ») ; l'historique des matchs est conservé. Les inscriptions aux tournois BROUILLON / OUVERT sont retirées.
- Garde-fous (409) : on ne peut pas se cibler soi-même, ni cibler un autre ADMIN, ni supprimer un joueur qui a un match PLANIFIÉ ou EN COURS.
- Le service parle à Keycloak avec le client `esport-admin-service` (compte de service, rôles `manage-users` + `view-users`).

Comptes de test (mot de passe = identifiant) : `admin`, `organizer`, `player`.
Console Keycloak : http://localhost:8180 (admin / admin).

## Fonctionnement d'un tournoi
1. L'organisateur crée le tournoi (BROUILLON) puis **ouvre les inscriptions** (OUVERT).
2. Les joueurs s'inscrivent (limite `maxParticipants` respectée, même en cas d'inscriptions simultanées).
3. L'organisateur **génère le bracket** (2, 4, 8 ou 16 joueurs) : têtes de série par ELO, le seed 1 ne croise le 2 qu'en finale.
4. Il lance et termine les matchs (l'ELO se met à jour, `MatchFinished` part dans RabbitMQ) puis clique **Tour suivant** jusqu'à la finale.
5. Il **clôture** le tournoi : le champion s'affiche.

## Démarrage (dans cet ordre)
```bash
cp .env.example .env                                   # mots de passe de développement (optionnel : valeurs par défaut identiques)
docker compose up -d                                   # MySQL, RabbitMQ, Keycloak (ou vos propres MySQL / RabbitMQ)
(cd eureka-server && ./mvnw spring-boot:run)           # Windows : .\mvnw.cmd spring-boot:run
(cd match-tournament-service && ./mvnw spring-boot:run)
(cd rating-service && ./mvnw spring-boot:run)
(cd api-gateway && ./mvnw spring-boot:run)
(cd frontend && npm install && npm start)              # http://localhost:4200
```
Java 21 requis. Eureka et la gateway rafraîchissent leur registre toutes les 5 s : la gateway voit un service démarré en ~10 s (503 avant).

> Si le port 3307 est déjà pris (ex. un MySQL local), lancez `MYSQL_PORT=3317 docker compose up -d` et passez
> `DB_URL=jdbc:mysql://127.0.0.1:3317/esport_match_db?useSSL=false&serverTimezone=UTC` (et `esport_rating_db` pour `rating-service`).

> **Migration depuis l'ancienne version** (base MySQL déjà créée avec l'ancien `docker-compose.yml`) : le volume garde l'ancien
> utilisateur `root` sans mot de passe. Recréez-le une fois avec `docker compose down -v && docker compose up -d`
> (efface les données de développement), ou créez l'utilisateur `esport` à la main. Pour conserver les notes ELO existantes,
> lancez ensuite `scripts/migrate-ratings.sql` (copie `esport_match_db.player_ratings` vers `esport_rating_db`).

### Données d'exemple (8 vrais comptes + 5 tournois)
Windows (PowerShell) : `.\scripts\seed.ps1` — Linux / macOS : `./scripts/seed.sh` (curl + python3).
Les scripts créent les comptes `alice, bruno, chloe, dylan, emma, farid, giulia, hugo` (mot de passe = identifiant) via l'API d'administration de Keycloak
(`admin` / `admin`), puis les font s'inscrire et jouer. À lancer une seule fois.

## Toute la plateforme : Match & Tournament + Stream + Smart Training + Coaching + Boutique + Recrutement
```powershell
.\start-all.ps1           # démarre les six projets (ajouter -Build après une modification du code)
.\start-all.ps1 -Stop     # arrête tout, sans rien supprimer
```
Prérequis : Docker Desktop, le MySQL local (3307) démarré, le projet Smart Training dans `..\smart-training` (sinon `-SmartDir <dossier>`), le projet Coaching dans `..\yosr-platform` (sinon `-CoachingDir <dossier>`), le projet Boutique dans `..\arij-platform` (sinon `-StoreDir <dossier>`), le projet Recrutement dans `..\yasmine-platform` (sinon `-RecruitmentDir <dossier>`) et le projet Stream dans `..\..\stream-platform\stream-platform` (sinon `-StreamDir <dossier>`).
Si PowerShell refuse les scripts : `powershell -ExecutionPolicy Bypass -File .\start-all.ps1`.

| Site | Adresse | API |
| --- | --- | --- |
| Match & Tournament (NexusPlay) | http://localhost:4200 | gateway http://localhost:8090 |
| Stream (Arena Live) | http://localhost:4300 | la même gateway : `/api/streams`, `/api/replays`, `/ws` (chat) |
| Smart Training | http://localhost:3000 | http://localhost:8000, qui lit la gateway |
| Coaching | http://localhost:4400 | la même gateway : `/api/coaching` |
| Boutique et portefeuille | http://localhost:4500 | la même gateway : `/api/store`, `/api/inventory`, `/api/wallets` |
| Recrutement | http://localhost:4600 | la même gateway : `/api/openings`, `/api/applications`, `/api/recruitment` |

- **Un seul compte** : les six sites utilisent le realm Keycloak `esport` ; connecté sur l'un, on l'est sur les autres. L'identifiant du joueur est le même partout (`sub` du jeton).
- **Une seule infrastructure** : RabbitMQ, Keycloak, Eureka et la gateway sont ceux de ce projet. Le Stream garde PostgreSQL, Redis et MediaMTX ; le Coaching garde son Config Server (port non publié) et enregistre dans le MySQL local, base `coaching_db`.
- **Événement** : au démarrage d'un direct, Stream publie `stream.started` sur l'exchange `gaming.events`. `match-tournament-service` le reçoit
  (`match-tournament.stream-started.queue`, erreurs dans `match-tournament.stream-started.dlq`) et notifie les autres participants des tournois ouverts ou en cours du joueur, une fois par direct.
- **Coaching** : `coaching.booked|confirmed|completed|cancelled` sur le même exchange `gaming.events` (`match-tournament.coaching.queue`, erreurs dans `….dlq`) :
  le coach ou le joueur concerné est notifié. Le profil d'un coach renvoie vers ses offres, et Smart Training propose des offres pour les jeux du joueur.
  Le rôle Keycloak `COACH` permet de créer des offres (compte de démonstration `coach` / `coach`). Pour nommer un autre coach : console Keycloak (http://localhost:8180, realm `esport`), Users > le compte > Role mapping > `COACH`.
  Pour réserver, il faut 10 coins par euro (vérifiés, pas débités ; `WALLET_REQUIRED=false` pour ne pas vérifier). Un joueur recruté par une organisation paie 20 % de moins (voir Recrutement). Sans `STRIPE_SECRET_KEY`, le paiement est simulé et affiché comme tel.
- **Boutique et coins** (`wallet-service`, `store-inventory-service`, bases `wallet_db` et `store_db` du MySQL local) :
  500 coins offerts à la première visite, puis 50 par match gagné : `match.finished` sur `esport.exchange` ➜ `wallet.match-finished`, une seule fois par match (erreurs dans `wallet.dlq`).
  Achats, remboursements et séances terminées (`inventory.#` sur `gaming.events` ➜ `wallet.transactions`) forment l'historique. Un objet équipé s'affiche sur le profil du joueur.
  Débit et crédit entre services passent par `/internal/wallets/**`, refusé par la gateway ; les ports des deux services ne sont pas publiés.
- **Recrutement** (`recruitment-service`, base `recruitment_db` du MySQL local) : un compte `RECRUITER`, `ORGANIZER` ou `ADMIN` publie des offres, tout joueur connecté postule.
  Seul l'auteur d'une offre (ou un ADMIN) la modifie et traite ses candidatures. Compte de démonstration `recruiter` / `recruiter` ; pour nommer quelqu'un d'autre : même manipulation Keycloak que pour `COACH`, rôle `RECRUITER`.
  Le tournoi lié à une offre et l'ELO minimum sont vérifiés auprès de `match-tournament-service` et `rating-service` (classement arrêté : la candidature passe sans ce contrôle).
  Événements sur `gaming.events` : `application.submitted` prévient l'auteur de l'offre et `offer.accepted` le joueur (`match-tournament.recruitment.queue`, erreurs dans `….dlq`) ;
  `offer.accepted` donne aussi −20 % sur le coaching (`coaching.offer-accepted`), même si le recrutement est arrêté ensuite. `match.finished` alimente ses statistiques, une seule fois par match (erreurs dans `recruitment.dlq`).
  Offres et candidatures d'exemple : `python scripts/seed_recruitment.py` (après `seed_tunisia.py` ; peut être relancé).
- **Heure** : le service des tournois tourne à l'heure de Tunis (`APP_TZ` pour en changer) ; en UTC, dates et alertes « va commencer » étaient décalées d'une heure.
- **Redémarrage d'un service** : la gateway le retrouve en quelques secondes (cache DNS et liste des instances : 5 s) et répond 503 entre-temps.
- **Dans les pages** : directs en cours sur le dashboard, bouton « En direct » sur le profil du joueur, directs et rediffusions dans Smart Training. Si le Stream est arrêté, ces éléments disparaissent et le reste fonctionne.
- **Sécurité** : les adresses internes `/internal/**` (MediaMTX ↔ Stream) sont refusées par la gateway et le port 8085 n'est pas publié.
- **Ne pas utiliser `docker compose down` sur ce projet** : les comptes Keycloak sont dans le conteneur (voir plus bas).

## Tout lancer dans Docker (microservices + frontend)
`docker-compose.apps.yml` ajoute Eureka, la gateway, `match-tournament-service`, `rating-service` et le frontend (nginx) à l'infrastructure de `docker-compose.yml`.
La base reste ici le **MySQL local (3307)** : les conteneurs l'atteignent via `host.docker.internal` (identifiants `APP_DB_USERNAME` / `APP_DB_PASSWORD`, par défaut `root` sans mot de passe).
N'indiquez **pas** le service `mysql` (il entrerait en conflit avec le MySQL local sur le port 3307). Arrêtez d'abord les services lancés à la main (ports 8761, 8090, 8081, 8082, 4200).
Les images n'embarquent que le résultat : **compilez d'abord** les jars et le frontend (JDK 21 ou plus récent, Node 20), puis construisez les images.
```bash
(cd eureka-server && ./mvnw -DskipTests package)       # idem pour api-gateway, match-tournament-service, rating-service ; Windows : .\mvnw.cmd
(cd frontend && npm ci && npm run build)
docker compose -f docker-compose.yml -f docker-compose.apps.yml up -d --build rabbitmq keycloak eureka-server match-tournament-service rating-service api-gateway frontend
```
Application : http://localhost:4200 · gateway : http://localhost:8090 · service : http://localhost:8081 · Keycloak : http://localhost:8180.

**Faire communiquer d'autres microservices avec ce projet** : leurs conteneurs rejoignent le réseau `matchtournoi_default` (le nom suit le dossier du projet) :
```yaml
networks:
  default:
    name: matchtournoi_default
    external: true
```
Ils appellent alors `http://match-tournament-service:8081`, `http://rating-service:8082` ou `http://api-gateway:8090` (jeton Keycloak requis hors lecture publique), ou résolvent les services via Eureka (`http://eureka-server:8761/eureka/`). Depuis l'hôte ou une autre machine : `http://<ip>:8090` et `:8081`.
Les jetons restent émis pour `http://localhost:8180` ; les conteneurs lisent les clés publiques sur `keycloak:8080` (voir `docker-compose.apps.yml`).
`keycloak/data-backup/` est une sauvegarde locale des comptes Keycloak (ignorée par git) : le conteneur Keycloak ne doit pas être recréé sans elle, ses comptes n'ont pas de volume.

## API (via la gateway, `Authorization: Bearer <token>`)
- Lecture publique (**visiteur compris**, sans jeton) : `GET /api/players?q=`, `/api/players/{id}`, `/api/players/avatars`, `/api/players/{id}/avatar`, `/api/tournaments?status=&q=`, `/api/tournaments/{id}/participants`, `/api/matches?tournamentId=&status=&playerId=`, `/api/ratings?gameId=`, `/api/ratings/players/{id}/all`, `/api/stats`
- Connecté : `GET /api/me`, `PUT /api/me` (`{displayName, bio}`), `PUT /api/me/avatar` (`{preset:"av-07"}`), `POST /api/me/avatar` (multipart `file`), `DELETE /api/me/avatar`
- Joueur : `POST|DELETE /api/tournaments/{id}/register`
- Organisateur / admin : `POST /api/tournaments`, `PUT /api/tournaments/{id}/open|finish|cancel`, `POST /api/tournaments/{id}/bracket|next-round`,
  `POST|DELETE /api/tournaments/{id}/participants/{playerId}`, `POST /api/matches`, `PUT /api/matches/{id}/start|finish|cancel`
- Admin : `DELETE /api/tournaments/{id}`, `DELETE /api/matches/{id}`, `GET /api/admin/users?q=&status=&page=`, `PUT /api/admin/users/{id}/block|unblock`, `DELETE /api/admin/users/{id}`
- Listes paginées : `{content, page, size, totalElements, totalPages}`.

## Variables d'environnement
`DB_URL`, `DB_USERNAME` (défaut `esport`), `DB_PASSWORD` (défaut `esport`), `RABBIT_HOST`, `RABBIT_USERNAME`, `RABBIT_PASSWORD`, `EUREKA_URL`, `KEYCLOAK_ISSUER`, `CORS_ORIGINS` (gateway), `RATING_URL` et `OUTBOX_POLL_MS` (match-tournament-service), `KEYCLOAK_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_ADMIN_CLIENT_ID`, `KEYCLOAK_ADMIN_SECRET` (gestion des comptes). Voir `.env.example`.

## Tests
Dans chaque module : `./mvnw test`.
- `match-tournament-service` : scénarios complets (visiteur, inscriptions, tournoi plein, bracket jusqu'à la finale, droits par rôle, suppression admin, événements dans l'outbox) sur H2 avec de vrais JWT signés ; relais outbox (ordre, broker en panne). Le schéma est créé par Flyway puis **validé** par Hibernate.
- `rating-service` : ELO, idempotence (même match livré deux fois), classement, schéma Flyway validé.
- `api-gateway` : règles d'accès du visiteur (Stream et Coaching compris), API internes refusées, réponse de repli du disjoncteur.
- `frontend` : rôles, messages d'erreur, notifications, classement, tournoi : `npx ng test --watch=false --browsers=ChromeHeadless`.
