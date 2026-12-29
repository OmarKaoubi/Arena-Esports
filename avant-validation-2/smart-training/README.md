# Smart Training & Matching
Microservice commun : plan d'entraînement à partir des statistiques d'un joueur, et score de compatibilité joueur / organisation.
React (front, port 3000) · Python FastAPI (API, port 8000) · PostgreSQL.

## Lancer
Le plus simple : `start-all.ps1` du projet « match tournoi » (`..\match tournoi\start-all.ps1`), qui démarre les six projets. Sinon, la plateforme « match tournoi » doit tourner (gateway et Keycloak).
```bash
(cd frontend && npm install && npm run build)
docker compose up -d --build
```
Application : http://localhost:3000 · documentation de l'API : http://localhost:8000/api/docs

Une fois par installation, Keycloak doit connaître le client public `smart-training-web`
(redirection `http://localhost:3000/*`, PKCE S256).

## API (pour les autres microservices : `http://smart-training-api:8000` sur le réseau `matchtournoi_default`)
| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/health`, `/api/players?q=`, `/api/players/{id}/stats` | public |
| GET | `/api/players/{id}/matches-fit` | public |
| GET | `/api/players/{id}/streams`, `/api/players/{id}/coaching` | public (liste vide si le Stream ou le Coaching est arrêté) |
| GET / POST | `/api/players/{id}/training-plans?game_id=` | le joueur, ORGANIZER, ADMIN |
| GET / POST | `/api/organisations` | public / ORGANIZER, ADMIN |

## Communication
- **REST (synchrone)** : lit les profils, notes ELO et matchs par la gateway (`http://api-gateway:8090`).
- **RabbitMQ** : consomme `MatchFinished` (`esport.exchange` / `match.finished`, file `smart-training.match-finished`,
  erreurs dans `….dlq`) et marque les plans des deux joueurs « à actualiser ». Consomme aussi `player.deleted` : le nom
  du compte supprimé disparaît de ses plans. Ne publie aucun événement.
- Pas encore branché : le service **Engagement** (il n'existe pas encore).

Le moteur (`backend/app/engine.py`) est à base de règles explicables, sans service d'IA externe.
Les organisations d'exemple sont fictives.

## Tests
Rien à lancer avant (base temporaire, plateforme et Keycloak simulés) :

```
cd backend
pip install -r requirements-dev.txt
python -m pytest
```
