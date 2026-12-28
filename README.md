# 🎮 Esport Platform — Microservices Spring Boot

![CI coaching-service](https://github.com/yosrlaouini2003-glitch/esport-platform/actions/workflows/coaching-ci.yml/badge.svg)

Plateforme e-sport : coaching de joueurs, portefeuille de coins, boutique / inventaire et recrutement par des organisations.
Architecture **microservices** : Spring Boot 4, Spring Cloud (Config, Eureka, Gateway), Keycloak, RabbitMQ, Docker Compose.

---

## 👥 Équipe et microservices

| Membre | Microservice | Port | Base de données |
|---|---|---|---|
| Yosr | **coaching-service** (offres, créneaux, réservations, paiement Stripe, avis, notes de progression) | 8084 | H2 |
| Arij | **wallet-service** (portefeuille de coins) | 8082 | H2 |
| Arij | **store-inventory-service** (boutique + inventaire) | 8085 | H2 |
| Yasmine | **recruitment-service** (offres de recrutement + candidatures) | 8083 | MySQL |
| Équipe | config-server · discovery-service (Eureka) · gateway-service | 8888 · 8761 · 8090 | — |

---

## 🏗️ Architecture

```
                 ┌──────────── Keycloak (8180) : jetons JWT, rôles PLAYER / COACH / ADMIN
                 │
Client ──► API Gateway (8090) ──lb://──► coaching · wallet · store-inventory · recruitment
                 │                         │            ▲
                 └── Eureka (8761) ◄───────┘            │ RabbitMQ (exchange topic "esport.events")
                     Config Server (8888) ◄── config-repo/
```

### 🔄 Communication entre microservices

| # | Type | De → Vers | Technologie | Détail |
|---|---|---|---|---|
| S1 | Synchrone | coaching → wallet | OpenFeign + Eureka + Resilience4j | Vérifie le solde avant une réservation (fallback 503 si indisponible) |
| S2 | Synchrone | coaching → recruitment | OpenFeign + Eureka + Resilience4j | Réduction de 20 % pour un joueur accepté par une organisation (dégradation gracieuse) |
| A1 | Asynchrone | recruitment → coaching | RabbitMQ (`offer.accepted`) | Copie locale du joueur membre : la réduction marche même si recruitment est arrêté |
| — | Asynchrone | coaching → tous | RabbitMQ (`coaching.booked/confirmed/completed/cancelled`) | Événements publiés après le commit (`@TransactionalEventListener`) |
| — | Asynchrone | store-inventory → wallet | RabbitMQ (`inventory.*`) | Historique des achats / remboursements |

---

## 🚀 Lancement (Docker Compose)

### Prérequis
- Docker Desktop démarré
- (optionnel) une clé Stripe **de test** pour le paiement

### Étapes
```bash
# 1. Secret Stripe (le fichier .env n'est jamais poussé sur Git)
cp .env.example .env        # puis mettre votre clé sk_test_... dans .env

# 2. Lancer toute la plateforme (10 conteneurs)
docker compose up -d --build

# 3. Suivre le démarrage (attendre les "(healthy)")
docker compose ps
```

Ordre de démarrage garanti par des **healthchecks** + `depends_on: condition: service_healthy` :
`rabbitmq · mysql · keycloak · config-server · discovery` ➜ `gateway · coaching · wallet · store-inventory · recruitment`

Arrêter : `docker compose down` (ajouter `-v` pour effacer les données MySQL / RabbitMQ).

---

## 🌐 Ports et interfaces

| Interface | URL | Identifiants |
|---|---|---|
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
| `coach1` | `password` | COACH | — |
| `admin1` | `password` | ADMIN | — |

Obtenir un jeton (client public `esport-front`) :
```bash
curl -X POST http://localhost:8180/realms/esport/protocol/openid-connect/token \
  -d grant_type=password -d client_id=esport-front \
  -d username=player1 -d password=password
```
- Sans jeton ➜ **401** · Mauvais rôle ➜ **403**
- Le realm est exporté dans `keycloak/realm-esport.json` et **importé automatiquement** au démarrage.

---

## 🧪 Tests et qualité

- Tests unitaires coaching (JUnit 5, Mockito, AssertJ) : `cd coaching-service && ./mvnw test`
- **CI GitHub Actions** (`.github/workflows/coaching-ci.yml`) : build + tests + validation du `docker-compose.yml` à chaque push / pull request
- Collection Postman : dossier `postman/`
- Erreurs au format **Problem Details** (RFC 9457) : `type`, `title`, `status`, `detail`, `instance`

---

## 🎬 Scénario de démonstration (coaching)

1. `coach1` crée une offre et un créneau
2. `player1` réserve ➜ appels **wallet** (solde) et **recruitment** (réduction), création du paiement **Stripe** (`pi_...`), événement `coaching.booked`
3. `player1` paie (`pm_card_visa`) ➜ `PAID` · `coach1` confirme ➜ `CONFIRMED`
4. Tolérance aux pannes : arrêter `wallet-service` ➜ réservation refusée proprement (**503**, pas de plantage)

---

## 📌 Écarts par rapport à la validation 1

| Prévu en validation 1 | Réalisé | Justification |
|---|---|---|
| *(à compléter par l'équipe)* | | |
| Paiement par un microservice dédié | Paiement **Stripe** intégré à coaching (mode test) | Vraie API de paiement, moins de services à maintenir |

---

## 📁 Structure du dépôt

```
config-repo/              configuration centralisée (Config Server)
config-server/  discovery-service/  gateway-service/
coaching-service/  wallet-service/  store-inventory-service/  recruitment-service/
keycloak/                 realm exporté (import automatique)
postman/                  collection de tests
docker-compose.yml        lancement de toute la plateforme
.github/workflows/        intégration continue
```