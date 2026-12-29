# 🎮 Esport Platform — Microservices Spring Boot

![CI coaching-service](https://github.com/OmarKaoubi/Arena-Esports/actions/workflows/coaching-ci.yml/badge.svg)

Plateforme e-sport : coaching de joueurs, portefeuille de coins, boutique / inventaire et recrutement par des organisations.
Architecture **microservices** : Spring Boot 4, Spring Cloud (Config, Eureka, Gateway), Keycloak, RabbitMQ, Docker Compose, front **Angular 21**.

---

## 👥 Équipe et microservices

| Membre | Microservice | Port | Base de données |
|---|---|---|---|
| Yosr | **coaching-service** (offres, créneaux, réservations, paiement Stripe, avis, notes de progression) | 8084 | H2 |
| Arij | **wallet-service** (portefeuille de coins) | 8082 | H2 |
| Arij | **store-inventory-service** (boutique + inventaire) | 8085 | H2 |
| Yasmine | **recruitment-service** (offres de recrutement + candidatures) | 8083 | MySQL |
| Omar | **✏️ microservice partagé** (✏️ technologie avancée) | ✏️ | ✏️ |
| Équipe | config-server · discovery-service (Eureka) · gateway-service | 8888 · 8761 · 8090 | — |
| Équipe | **frontend Angular** (nginx) | 4200 | — |

---

## 🏗️ Architecture

```
                         ┌──── Keycloak (8180) : jetons JWT, rôles PLAYER / COACH / ADMIN
                         │
Front Angular (4200) ──► API Gateway (8090) ──lb://──► coaching · wallet · store-inventory · recruitment
                         │                               │            ▲
                         └── Eureka (8761) ◄─────────────┘            │ RabbitMQ (exchange topic "esport.events")
                             Config Server (8888) ◄── config-repo/
```

Diagrammes détaillés (architecture + séquences) : `Documentation/Diagrams/`.

### 🔄 Communication entre microservices

| # | Type | De → Vers | Technologie | Détail |
|---|---|---|---|---|
| S1 | Synchrone | coaching → wallet | OpenFeign + Eureka + Resilience4j | Vérifie le solde avant une réservation (fallback 503 si indisponible) |
| S2 | Synchrone | coaching → recruitment | OpenFeign + Eureka + Resilience4j | Réduction de 20 % pour un joueur accepté par une organisation (dégradation gracieuse) |
| A1 | Asynchrone | recruitment → coaching | RabbitMQ (`offer.accepted`) | Copie locale du joueur membre : la réduction marche même si recruitment est arrêté |
| A2 | Asynchrone | coaching → wallet | RabbitMQ (`inventory.coaching-completed`) | Séance terminée ➜ ligne `COACHING_COMPLETED` dans l'historique du wallet |
| — | Asynchrone | coaching → tous | RabbitMQ (`coaching.booked/confirmed/completed/cancelled`) | Événements publiés après le commit (`@TransactionalEventListener`) |
| — | Asynchrone | store-inventory → wallet | RabbitMQ (`inventory.*`) | Historique des achats / remboursements |

---

## 🚀 Lancement (Docker Compose)

### Prérequis
- Docker Desktop démarré
- (optionnel) une clé Stripe **de test** pour le paiement

### Étapes
```bash
# 0. Se placer dans le dossier Backend
cd Backend

# 1. Secret Stripe (le fichier .env n'est jamais poussé sur Git)
cp .env.example .env        # Windows : Copy-Item .env.example .env
                            # puis mettre votre clé sk_test_... dans .env

# 2. Lancer toute la plateforme (11 conteneurs, front compris)
docker compose up -d --build

# 3. Suivre le démarrage (attendre les "(healthy)")
docker compose ps
```

Sans clé Stripe, tout fonctionne sauf le paiement.

Ordre de démarrage garanti par des **healthchecks** + `depends_on: condition: service_healthy` :
`rabbitmq · mysql · keycloak · config-server · discovery` ➜ `gateway · coaching · wallet · store-inventory · recruitment` ➜ `frontend`

Arrêter : `docker compose down` (ajouter `-v` pour effacer les données MySQL / RabbitMQ).

### Dans la plateforme complète (avec Match & Tournoi, Stream et Smart Training)
`Backend/docker-compose.platform.yml`, un fichier autonome, à utiliser **sans** `docker-compose.yml` et jamais en même temps (mêmes ports).
Le script `start-all.ps1` du projet « match tournoi » démarre tout dans le bon ordre.

| | Seul (`docker-compose.yml`) | Dans la plateforme |
|---|---|---|
| Site | http://localhost:4200 | http://localhost:4400 |
| Client Keycloak | `esport-front` | `coaching-web` (même realm `esport`, compte de démonstration `coach` / `coach`) |
| Keycloak, Eureka, RabbitMQ, Gateway | les siens | ceux de la plateforme |
| Exchange RabbitMQ | `esport.events` | `gaming.events` |
| Base de données | H2 en mémoire | MySQL local (3307), base `coaching_db` |
| Portefeuille (wallet) | obligatoire | obligatoire aussi : 10 coins par euro, vérifiés dans le wallet-service d'Arij (`WALLET_REQUIRED=false` pour s'en passer) |
| Réduction organisation (−20 %) | recruitment-service de ce dépôt | recruitment-service de Yasmine (`..\yasmine-platform`) ; membres dans la table `organization_members` |
| Paiement | Stripe (mode test) | Stripe si `STRIPE_SECRET_KEY` est dans `Backend/.env`, sinon simulé et affiché comme tel |

Configuration : `Backend/config-repo/coaching-service-platform.yml` et `Frontend/esport-front/src/app/config.platform.ts`.

---

## 🌐 Ports et interfaces

| Interface | URL | Identifiants |
|---|---|---|
| **Front Angular** | http://localhost:4200 | compte Keycloak (ci-dessous) |
| **API Gateway** (point d'entrée unique) | http://localhost:8090 | jeton Keycloak |
| **Swagger UI central** (via la Gateway) | http://localhost:8090/swagger-ui.html | bouton *Authorize* + jeton |
| Eureka | http://localhost:8761 | — |
| Keycloak (admin) | http://localhost:8180 | `admin` / `admin` |
| RabbitMQ (interface web) | http://localhost:15672 | `guest` / `guest` |
| Config Server | http://localhost:8888 | — |
| MySQL (recruitment) | localhost:3310 | `root` / *(vide)* |

---

## 🔐 Sécurité — comptes de test (realm `esport`)

| Utilisateur | Mot de passe | Rôle | Attribut |
|---|---|---|---|
| `player1` | `password` | PLAYER | `player_id = 1` |
| `player2` | ✏️ | PLAYER | `player_id = 2` |
| `coach1` | `password` | COACH | — |
| `coach2` | ✏️ | COACH | — |
| `admin1` | `password` | ADMIN | — |

- **Inscription** : le lien *Register* de la page de connexion crée un compte avec le rôle **PLAYER** par défaut.
- Un coach est créé par l'admin dans la console Keycloak (rôle **COACH**).

Obtenir un jeton (client public `esport-front`) :
```bash
curl -X POST http://localhost:8180/realms/esport/protocol/openid-connect/token \
  -d grant_type=password -d client_id=esport-front \
  -d username=player1 -d password=password
```
- Sans jeton ➜ **401** (Gateway) · Mauvais rôle ➜ **403** (`@PreAuthorize` dans le microservice)
- Le realm est exporté dans `Backend/keycloak/realm-esport.json` (copie dans `Documentation/`) et **importé automatiquement** au démarrage.

---

## 🧪 Tests et qualité

- Tests unitaires coaching (JUnit 5, Mockito, AssertJ) : `cd Backend/coaching-service && ./mvnw test`
- **CI GitHub Actions** (`.github/workflows/coaching-ci.yml`) : build + tests + validation du `docker-compose.yml` à chaque push / pull request
- Collection Postman : `Documentation/coaching-service.postman_collection.json` (envoyer d'abord *Token (player1)* ou *Token (coach1)*, toutes les requêtes passent par la Gateway)
- OpenAPI : `Documentation/coaching-service.openapi.json`
- Erreurs au format **Problem Details** (RFC 9457) : `type`, `title`, `status`, `detail`, `instance`

---

## 🎬 Scénario de démonstration (depuis le front, http://localhost:4200)

1. `coach1` se connecte et crée une offre et un créneau
2. `player1` réserve ➜ appels **wallet** (solde) et **recruitment** (réduction), création du paiement **Stripe** (`pi_...`), événement `coaching.booked`
3. `player1` paie (carte acceptée ➜ `PAID`, carte refusée ➜ reste `UNPAID`) · `coach1` confirme ➜ `CONFIRMED`
4. `coach1` termine la séance ➜ **A2** : ligne `COACHING_COMPLETED` dans l'historique du wallet
5. Sécurité : appel sans jeton (**401**), `player1` sur une route coach (**403**)
6. Tableau de bord **Eureka** : tous les services `UP`
7. Tolérance aux pannes : `docker compose stop wallet-service` ➜ réservation refusée proprement (**503**, pas de plantage)

---

## 📌 Écarts par rapport à la validation 1

| Prévu en validation 1 | Réalisé | Justification |
|---|---|---|
| *(✏️ à compléter par l'équipe)* | | |
| Paiement par un microservice dédié | Paiement **Stripe** intégré à coaching (mode test) | Vraie API de paiement, moins de services à maintenir |

---

## 📁 Structure du dépôt

```
Backend/
  config-repo/              configuration centralisée (Config Server)
  config-server/  discovery-service/  gateway-service/
  coaching-service/  wallet-service/  store-inventory-service/  recruitment-service/
  keycloak/                 realm exporté (import automatique)
  docker-compose.yml        lancement de toute la plateforme
  .env.example              modèle des variables secrètes
Frontend/
  esport-front/             application Angular (appelle uniquement la Gateway)
Documentation/
  Diagrams/                 architecture + diagrammes de séquence
  Presentation/             support de soutenance
  coaching-service.postman_collection.json
  coaching-service.openapi.json
  realm-esport.json
.github/workflows/          intégration continue
```