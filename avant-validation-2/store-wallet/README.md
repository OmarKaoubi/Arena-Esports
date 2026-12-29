# Arena-Esports
Arena — Multi-microservice web platform for gaming &amp; esports. Tournament management, matchmaking, rankings, real-time features, and more.

## Avec la plateforme complète (Match & Tournament, Stream, Smart Training, Coaching, Recrutement)

`..\match tournoi\start-all.ps1` démarre tout ; le site est sur http://localhost:4500. Ajouter `-Build` après une modification du code.

| | Seul (`docker-compose.yml`) | Dans la plateforme (`docker-compose.platform.yml`) |
|---|---|---|
| Services | gateway, Eureka, RabbitMQ, Keycloak de ce dépôt | ceux de Match & Tournament (realm `esport`, client `store-web`) |
| Données | en mémoire (H2) | MySQL local 3307 : `wallet_db`, `store_db` |
| Joueur | identifiant du compte Keycloak (`sub`) | le même sur tous les sites |

- 500 coins de bienvenue, 50 par match gagné ; un remboursement rend le prix payé.
- Connexion sur la page Keycloak commune (pas de formulaire dans le site) ; l'accueil et la boutique sont ouverts aux visiteurs.
- Photos des objets : ajoutées par l'ADMIN dans le formulaire (PNG, JPEG ou WebP, réduites avant l'envoi), gardées dans la base et publiques (`GET /api/store/items/{id}/image`).
- Chacun ne voit et ne modifie que son portefeuille et son inventaire ; le catalogue et les crédits sont réservés à l'ADMIN.
- Ne pas lancer les deux modes en même temps.
