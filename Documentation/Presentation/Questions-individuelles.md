# Questions individuelles

Chacun ouvre son code, montre son API dans [Swagger par la gateway](http://localhost:8090/swagger-ui.html) et fait une petite modification.
La répartition ci-dessous vient des dépôts et des README : **l'équipe doit la confirmer avant la soutenance.**

Après une modification dans `Backend` : `docker compose up -d --build nom-du-service` (prévoir une à deux minutes, à lancer avant de répondre à la suite).

## Pour tout le monde

**Comment un service en trouve-t-il un autre ?** Il s'inscrit dans Eureka sous son nom. `@FeignClient(name = "rating-service")` ne contient aucune adresse : Eureka la donne au moment de l'appel.

**Quand choisir OpenFeign ou RabbitMQ ?** OpenFeign quand la réponse est nécessaire pour continuer, par exemple pour savoir si le solde suffit. RabbitMQ quand on annonce un fait et que les autres peuvent réagir plus tard, par exemple un match terminé.

**Que vérifie la gateway dans un jeton ?** La signature avec les clés publiques de Keycloak, l'émetteur et la date d'expiration. Le microservice refait ce contrôle et vérifie le rôle.

**401 ou 403 ?** 401 : on ne sait pas qui appelle. 403 : on le sait, mais son rôle ne suffit pas.

**Pourquoi une base par service ?** Chacun peut changer ses tables sans casser les autres. Personne ne lit la base d'un autre service : on passe par son API ou par un événement.

**À quoi servent les healthchecks ?** `depends_on: condition: service_healthy` fait attendre qu'un service soit vraiment prêt, pas seulement démarré.

## Iyed : match-tournament, rating, smart-training

**Fichiers** : `MatchService`, `BracketService`, `OutboxService` ; `RatingService`, `MatchFinishedListener` ; `engine.py`, `eureka.py`.

- **Comment l'ELO est-il calculé ?** `RatingService` : résultat attendu selon l'écart entre les deux joueurs, puis variation de 32 points au maximum (`K_FACTOR`). Battre plus fort que soi rapporte plus.
- **Et si RabbitMQ livre deux fois le même match ?** La table `ProcessedMatch` retient les matchs déjà traités : le deuxième message est ignoré.
- **Et si RabbitMQ est arrêté quand le match se termine ?** L'événement est écrit dans la base avec le score (outbox), puis envoyé dès que RabbitMQ répond.
- **Et si le joueur n'a aucun match ?** Smart Training prépare un plan de départ avec ce que la plateforme sait déjà : le jeu et la date de son prochain tournoi, son premier adversaire, le club le plus accessible. Le joueur précise son niveau et son temps. Après le premier match, le plan est calculé sur ses vrais résultats. Ce sont des règles explicables (`starter.py`), pas une IA.
- **Pourquoi Smart Training en Python ?** L'énoncé demande des services qui communiquent, pas un langage unique. Il s'inscrit dans Eureka par son API REST et passe par la même gateway.
- **Modification** : passer `K_FACTOR` de 32 à 40 dans `RatingService`, reconstruire `rating-service`, terminer un match : l'ELO bouge davantage. Le test unitaire du calcul doit être adapté.

## Omar : stream (microservice avancé partagé)

**Fichiers** : `StreamController`, `MediaAuthService`, `BroadcastService`, `OutboxRelay`, `ChatController`.

- **Pourquoi est-il « avancé » et « partagé » ?** Vidéo, WebSocket, Redis et événements ; le profil NexusPlay, Smart Training et les notifications s'en servent.
- **Comment empêcher de diffuser à la place d'un autre ?** MediaMTX demande l'accord de stream-service avant chaque diffusion. `mayPublish` vérifie le chemin, la clé de ce direct et que le compte n'est pas bloqué.
- **Où est la clé ?** Nulle part en clair : seule son empreinte SHA-256 est enregistrée.
- **Pourquoi Redis ?** Compter les spectateurs change à chaque seconde ; l'écrire dans PostgreSQL serait inutile.
- **Modification** : dans `StreamRequest`, faire passer la longueur minimale du titre de 3 à 5, reconstruire `stream-service`, montrer le 400 dans Swagger.

## Yosr : coaching

**Fichiers** : `BookingService`, `SlotScheduleService`, `PaymentNotificationListener` et `EmailService`, `WalletClient` et son repli, `config-repo`.

- **Que se passe-t-il pendant une réservation ?** Le créneau est vérifié, puis recruitment (réduction de 20 % pour un membre d'une organisation), puis wallet (10 coins par euro au minimum), puis le paiement est préparé.
- **Et si wallet est arrêté ?** Le repli répond et la réservation est refusée proprement avec un 503.
- **Le paiement est-il réel ?** Stripe en mode test si une clé est fournie, sinon une simulation annoncée comme telle.
- **Quand part l'e-mail de confirmation ?** Après l'enregistrement du paiement (`@TransactionalEventListener`, `AFTER_COMMIT`) : si le paiement est annulé, rien ne part ; si Gmail ne répond pas, le paiement reste valide. Sans `MAIL_USERNAME`, aucun e-mail n'est envoyé.
- **Pourquoi `/schedule` en plus de `/slots` ?** `/slots` donne les créneaux libres, `/schedule` tous les créneaux à venir, occupés compris, sans dire qui a réservé.
- **À quoi sert le Config Server ?** La configuration de coaching est dans `config-repo`, hors du code du service.
- **Modification** : changer `ORGANIZATION_DISCOUNT` de 0.80 à 0.70 dans `BookingService`.

## Arij : wallet, store-inventory

**Fichiers** : `InventoryService`, `WalletClient`, `WalletService`, `MatchFinishedListener`.

- **Que se passe-t-il si l'achat échoue après le débit ?** `purchase` rembourse : c'est une compensation, car une transaction ne peut pas couvrir deux bases.
- **Pourquoi `/internal/wallets` ?** Seule la boutique peut débiter. La gateway refuse tous les chemins `/internal`.
- **Comment éviter de payer deux fois le même match ?** La transaction porte une référence unique, vérifiée avant de créditer.
- **Modification** : la récompense est un réglage, `match-win-coins: ${MATCH_WIN_COINS:50}` dans `application.yml`. Le passer à 75, reconstruire `wallet-service`, terminer un match.

## Yasmine : recruitment

**Fichiers** : `OpeningService`, `ApplicationService`, `PartnerService`, `RatingClient`, `GlobalExceptionHandler`.

- **Comment l'ELO minimum est-il vérifié ?** À la candidature, `PartnerService.checkEligibility` demande l'ELO du joueur à rating-service par OpenFeign. Trop bas : 409 avec les deux valeurs. Joueur sans classement sur ce jeu : il peut postuler.
- **Que se passe-t-il si rating-service est arrêté ?** Par choix, la candidature passe sans ce contrôle et le journal le note : le recruteur décide de toute façon. Avec `recruitment.sync.strict=true`, elle serait refusée en 503. La page « Autour d'une offre » affiche ce qui répond encore.
- **Qu'est-ce que Problem Details ?** Un format d'erreur standard (RFC 9457) : type, titre, code, détail, adresse. `GlobalExceptionHandler` le produit pour toutes les erreurs.
- **À quoi servent Prometheus et Grafana ?** Prometheus lit `/actuator/prometheus` de recruitment-service toutes les 10 secondes ; Grafana affiche les requêtes, les erreurs 5xx, la latence et la mémoire. Cette adresse n'est pas accessible par la gateway.
- **Modification** : ajouter une règle de validation dans la requête d'une offre, par exemple un titre d'au moins 5 caractères, et montrer le 400.
