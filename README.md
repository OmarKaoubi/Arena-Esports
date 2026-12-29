# NexusPlay V2

Plateforme esport : tournois, classement ELO, coaching, boutique, recrutement, entraînement et directs vidéo.
Neuf applications inscrites dans Eureka, une seule gateway sécurisée par Keycloak, six sites web, un seul Docker Compose.

![Architecture](Documentation/Diagrams/01-architecture.png)

## Lancer

Il faut Docker Desktop (8 Go de mémoire pour Docker), Internet au premier lancement et environ 15 Go libres.

```bash
cd Backend
docker compose up -d --build
```

La première construction télécharge les dépendances et peut être longue. Ensuite, `docker compose up -d` démarre tout en une à deux minutes.
Au premier démarrage, le conteneur `demo-data` crée les données de démonstration en une minute environ : `docker compose logs -f demo-data`.

| Action | Commande (dans `Backend`) |
|---|---|
| État des services | `docker compose ps` |
| Arrêter sans rien perdre | `docker compose stop` |
| Repartir des données de départ | `docker compose down -v` puis `docker compose up -d` |
| Vérifier toute la plateforme | `python scripts/verify_platform.py` |
| Montrer une panne | `python scripts/verify_platform.py --panne` |
| Ouvrir un direct sans OBS | `python scripts/demo_live.py` |
| Ajouter le monitoring de recruitment-service (Prometheus, Grafana) | `docker compose --profile monitoring up -d` |

Aucun fichier `.env` n'est nécessaire. Pour changer une valeur : copier `Backend/.env.example` en `Backend/.env`.
C'est aussi là que se règlent la clé Stripe et l'adresse Gmail qui envoie l'e-mail de confirmation d'un paiement de coaching. Sans elles, le paiement est simulé et aucun e-mail ne part.

## Adresses

| Adresse | Rôle |
|---|---|
| http://localhost:4200 | **NexusPlay** : tournois, matchs, jeux, profils, actualités |
| http://localhost:4300 | Arena Live : directs, chat, rediffusions |
| http://localhost:3000 | Smart Training : statistiques et plan d'entraînement du joueur connecté, même sans match joué |
| http://localhost:4400 | Coaching : offres et réservations |
| http://localhost:4500 | Boutique et portefeuille |
| http://localhost:4600 | Recrutement |
| http://localhost:8090 | API Gateway, [Swagger de tous les services](http://localhost:8090/swagger-ui.html) |
| http://localhost:8761 | Eureka |
| http://localhost:8180 | Keycloak (console : `admin` / `admin`) |
| http://localhost:15672 | RabbitMQ (`guest` / `guest`) |
| http://localhost:3001 | Grafana (`admin` / `admin`), si le monitoring est lancé ; Prometheus : http://localhost:9090 |

Ports aussi publiés : 1935 (RTMP), 8889, 8189 et 8887 (vidéo), 3308 (MySQL, depuis ce poste seulement).
Les microservices ne publient **aucun** port : on ne peut les appeler que par la gateway.

## Comptes de démonstration

| Identifiant | Mot de passe | Rôles |
|---|---|---|
| `admin` | `admin` | ADMIN, ORGANIZER, PLAYER |
| `organizer` | `organizer` | ORGANIZER, PLAYER |
| `player` | `player` | PLAYER |
| `coach` | `coach` | COACH, PLAYER |
| `recruiter` | `recruiter` | RECRUITER, PLAYER |

Une seule connexion sert pour les six sites. Les autres joueurs sont fictifs. Ces mots de passe ne conviennent qu'à une démonstration locale.

## Microservices

| Service | Rôle | Base | Technique |
|---|---|---|---|
| match-tournament-service | tournois, tableaux, matchs, jeux, profils, notifications | MySQL | Spring Boot 4, Java 21 |
| rating-service | classement ELO par jeu | MySQL | Spring Boot 4, Java 21 |
| coaching-service | offres, créneaux, réservations, paiement, notes de progression | MySQL | Spring Boot 4, Java 21, Config Server |
| wallet-service | portefeuille de coins | MySQL | Spring Boot 3, Java 17 |
| store-inventory-service | boutique et inventaire | MySQL | Spring Boot 3, Java 17 |
| recruitment-service | offres d'équipe et candidatures | MySQL | Spring Boot 4, Java 21 |
| smart-training-service | statistiques, plans, équipes compatibles | PostgreSQL | Python, FastAPI |
| **stream-service** | **microservice avancé partagé** : vidéo en direct, chat, rediffusions | PostgreSQL, Redis | Spring Boot 4, Java 17, MediaMTX |

Les échanges entre services (OpenFeign et RabbitMQ) sont dans [02-communications](Documentation/Diagrams/02-communications.png).

## Scénario de démonstration

1. Leïla (`organizer`) crée un tournoi League of Legends ; Yacine (`player`) et un autre joueur s'inscrivent.
2. Elle tire le tableau au sort, lance le match et saisit le score.
3. `match.finished` part dans RabbitMQ : rating recalcule l'ELO, wallet verse 50 coins au vainqueur, smart-training marque son plan « à refaire ».
4. Yacine voit son nouvel ELO sur son profil (OpenFeign vers rating) et achète un objet : la boutique débite son portefeuille (OpenFeign vers wallet).
5. Il postule à une offre d'équipe : recruitment vérifie son ELO (OpenFeign vers rating) et prévient l'organisation (RabbitMQ).
6. Il lance un direct sur Arena Live, visible sur son profil et dans Smart Training.

Déroulé minuté : [Soutenance.md](Documentation/Presentation/Soutenance.md). Diagramme : [03-scenario-principal](Documentation/Diagrams/03-scenario-principal.png).

## Sécurité

- La gateway et chaque microservice valident le jeton Keycloak. Sans jeton : **401**. Mauvais rôle : **403**.
- Les erreurs suivent le format Problem Details (`application/problem+json`).
- Les chemins `/internal/**` ne passent jamais par la gateway.
- La clé d'un direct n'est montrée qu'une fois ; seule son empreinte est enregistrée.
- Avant toute mise en ligne : changer tous les secrets de `.env`, activer HTTPS et retirer les comptes de démonstration.

## Écarts par rapport à la conception de la validation 1

| Prévu ou état à la validation 1 | Version 2 | Raison |
|---|---|---|
| Un `player-service` séparé | Les profils sont dans match-tournament-service, l'identité dans Keycloak | Éviter une deuxième copie des joueurs |
| Un microservice de paiement | Paiement Stripe en mode test dans coaching-service, simulé et annoncé comme tel sans clé | Moins de services à maintenir |
| Un projet et un Docker Compose par membre | Un seul Docker Compose, un seul Keycloak, un seul Eureka, une seule gateway | Lancer toute la plateforme d'une commande |
| Sécurité désactivable dans le recrutement | Toujours active | Exigence de la validation 2 |
| Smart Training hors du registre | Inscrit dans Eureka et routé en `lb://` | Même règle pour tous les services |
| Jeux et contenus d'exemple | Dix vrais jeux avec visuels officiels, guides et actualités sourcées | Rendre la plateforme crédible |

## Organisation du dépôt

```
Backend/         microservices, gateway, Eureka, docker-compose.yml, infra, scripts
Frontend/        six sites web, qui n'appellent que la gateway
Documentation/   Diagrams, Keycloak, Postman, Presentation, ASSETS.md
```

- [Collection Postman](Documentation/Postman/NexusPlay-V2.postman_collection.json) : 71 requêtes, à lancer avec le Runner.
- [Export du realm Keycloak](Documentation/Keycloak/README.md)
- [Présentation](Documentation/Presentation/NexusPlay-V2.pptx), [soutenance](Documentation/Presentation/Soutenance.md), [questions individuelles](Documentation/Presentation/Questions-individuelles.md), [grille](Documentation/Presentation/Grille.md)
- [Origine et droits des visuels](Documentation/ASSETS.md)

## En cas de problème

- **Port déjà utilisé** : arrêter l'autre programme, ou l'ancienne version de la plateforme (`start-all.ps1 -Stop`).
- **503 juste après le démarrage** : attendre que `docker compose ps` affiche `healthy` partout.
- **Un visuel de jeu manque** : une image remplaçante s'affiche. Reconstruire avec Internet : `docker compose build --no-cache nexusplay-web`.

NexusPlay was created under Riot Games' "Legal Jibber Jabber" policy using assets owned by Riot Games. Riot Games does not endorse or sponsor this project.
