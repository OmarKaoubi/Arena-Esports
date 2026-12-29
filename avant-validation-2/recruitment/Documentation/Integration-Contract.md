# Contrat d'intégration de Recruitment avec Coaching et Tournoi (basé sur leur code réel)

Sources : `coaching-service` (dépôts `esport-platform-master` et `Arena-Esports-yosr-platform`, port 8084) et
`match-tournament-service` (archive `Arena-Esports-match_tournoi`, port 8081). Leur code n'est pas modifié : seul Recruitment s'adapte.

## 0. Tournoi (match-tournament-service)
| Sens | Contrat réel | Usage dans Recruitment |
|---|---|---|
| Sync | `GET /api/tournaments/{id}` -> `{id, name, gameId, startDate, endDate, maxParticipants, status}` | valide le `tournamentId` d'une offre |
| Sync | `GET /api/ratings/players/{playerId}?gameId=` -> `{playerId, gameId, elo, matchesPlayed, wins, losses}` | Elo minimum à la candidature |
| Async | `match.finished` publié sur l'exchange **`esport.exchange`** (et non `esport.events`) | statistiques joueur (file `recruitment.match-finished.queue`) |

Tournoi exige un **JWT** sur ses `GET /api/**` : Recruitment recopie l'en-tête `Authorization` reçu de la Gateway dans ses appels Feign
(`FeignAuthConfig`). Sans jeton (Gateway en mode libre), Tournoi répond 401 et Recruitment renvoie 503 avec un message explicite.
Écart d'équipe à régler : Tournoi publie sur `esport.exchange`, Coaching/Wallet/Store sur `esport.events`. Recruitment écoute les deux ;
idéalement, Tournoi alignera `RabbitConfig.EXCHANGE` sur `esport.events`.


## 1. Synchrone (OpenFeign)

### Recruitment -> Coaching
| Appel Recruitment | Endpoint réel de Coaching | Accès | Usage |
|---|---|---|---|
| `CoachingClient.listOffers()` | `GET /api/coaching/offers` | public | offres de coaching actives ; Recruitment filtre par `gameId` |
| `CoachingClient.freeSlots(coachId)` | `GET /api/coaching/coaches/{coachId}/slots` | public | nombre de créneaux libres par coach |

Exposé dans Recruitment par `GET /api/openings/{id}/ecosystem` (clé `coaching`). Si Coaching est arrêté : `"available": false`, pas d'erreur.

### Coaching -> Recruitment (déjà codé côté Coaching, Recruitment y répond)
| Appel de Coaching (`RecruitmentClient`) | Endpoint de Recruitment | Usage |
|---|---|---|
| `GET /api/applications?playerId={String}` | `ApplicationController.findAll` -> `[{id, openingId, playerId, status, ...}]` | savoir si un joueur a une candidature `ACCEPTED` (réduction de 20 % à la réservation) |

## 2. Asynchrone (RabbitMQ)

Exchange commun de l'équipe : **`esport.events`** (topic, durable). Recruitment l'utilisait sous un autre nom (`esport.exchange`) : corrigé.

| Sens | Routing key | Contenu | Effet |
|---|---|---|---|
| Recruitment -> Coaching | `offer.accepted` | `{applicationId, openingId, organizationId, gameId, playerId, acceptedAt}` (identique à `OfferAcceptedEvent` de Coaching) | Coaching enregistre l'appartenance du joueur à l'organisation (file `coaching.offer-accepted`) |
| Coaching -> Recruitment | `coaching.booked`, `coaching.confirmed`, `coaching.completed`, `coaching.cancelled` | records de `CoachingEvents` (bookingId, coachId, playerId, ...) | consignés dans le journal de Recruitment (file `recruitment.coaching-events.queue`, binding `coaching.*`, page Communications, `GET /api/events`) |

Recruitment publie aussi `opening.published`, `opening.closed`, `application.submitted` (Coaching ne les écoute pas aujourd'hui).
