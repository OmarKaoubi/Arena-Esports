# Soutenance : 30 minutes

## Avant d'entrer (à faire 20 minutes avant)

1. Démarrer Docker Desktop, puis dans `Backend` : `docker compose down -v` et `docker compose up -d`. `down -v` efface les données de la plateforme et recrée celles de la démonstration.
2. `docker compose ps` : tout est `healthy`. `docker compose logs demo-data` finit par « Terminé ».
3. `python scripts/verify_platform.py` finit par « TOUT EST BON ». Refaire l'étape 1 pour repartir de données propres.
4. Navigateur principal, onglets dans l'ordre : Eureka (8761), Keycloak (8180), NexusPlay (4200), Arena Live (4300), Boutique (4500), Recrutement (4600), Swagger (8090/swagger-ui.html).
5. Fenêtre privée : NexusPlay connecté avec `organizer`. Fenêtre normale : connecté avec `player`.
6. Postman : importer la collection et lancer le dossier 0 (jetons valables 15 minutes).
7. Deux terminaux ouverts dans `Backend`.

## Présentation (5 minutes, diapositives 1 à 5)

| Temps | Diapositive | Idée à faire passer |
|---|---|---|
| 0:00 | 1 | Le nom, l'équipe |
| 0:30 | 2 | Un seul compte pour les tournois, l'entraînement, le coaching, la boutique, le recrutement et le direct |
| 1:30 | 3 | Le navigateur ne connaît que la gateway ; Eureka donne les adresses ; une base par service |
| 3:00 | 4 | Un événement met à jour quatre services ; OpenFeign quand il faut la réponse tout de suite |
| 4:00 | 5 | Les écarts avec la validation 1 et leur raison |

## Démonstration (15 minutes)

| Temps | Qui | Action | Résultat à montrer |
|---|---|---|---|
| 5:00 | Omar | Page Eureka | Neuf applications `UP` |
| 5:30 | Omar | Keycloak : realm `esport`, clients, rôles | Cinq rôles, un client par site |
| 6:00 | Iyed | `organizer` : Tournois, ouvrir « Coupe express de l'Ariana » | 7 inscrits sur 8 |
| 6:45 | Iyed | `player` : s'inscrire | 8 sur 8 ; une deuxième inscription est impossible |
| 7:30 | Iyed | `organizer` : « Générer le bracket », « Lancer » puis « Terminer » sur le match de Yacine, 3 pour Yacine et 1 pour l'autre | Le vainqueur passe en vert |
| 10:00 | Iyed | `player` : Mon profil | ELO en hausse, match dans l'historique |
| 11:00 | Arij | Boutique : Mes coins, puis acheter **Victory Dance** (100 coins) et l'équiper dans Mon inventaire | +50 coins, débit, objet visible sur le profil |
| 12:00 | Yasmine | Recrutement, page Offres : postuler à « Support pour l'équipe principale » | ELO affiché dans la candidature, notification pour `recruiter` |
| 13:00 | Yosr | Coaching : « Voir les créneaux », réserver l'offre à 20 € | Notification pour `coach` dans NexusPlay |
| 14:00 | Omar | `python scripts/demo_live.py`, ouvrir l'adresse affichée, écrire dans le chat | Vidéo en direct, visible aussi sur le profil |
| 16:00 | Yasmine | Postman, dossier 1 | 401 sans jeton, 403 avec `player`, 403 sur un chemin interne |
| 17:00 | Arij | `docker compose stop rating-service` | Dans Eureka, rating-service passe de `UP` à `DOWN` (actualiser la page) ; sa ligne disparaît seulement plus tard |
| 17:30 | Arij | NexusPlay : Classement, puis un profil | Message clair (503), profil affiché sans ELO |
| 18:30 | Arij | `docker compose start rating-service` | Tout revient en moins d'une minute |
| 19:30 | Yosr | Swagger par la gateway : choisir un service, « Authorize », essayer un appel | Réponse 200 ou 201 |

Ne pas acheter un objet à 500 coins avant le coaching : une séance à 20 € demande 200 coins, la réservation serait refusée (409). C'est aussi une bonne démonstration de la règle, si on la prépare.

Diagramme à garder ouvert : [03-scenario-principal](../Diagrams/03-scenario-principal.png).

## Questions (10 minutes)

Environ deux minutes par personne : [Questions-individuelles.md](Questions-individuelles.md).

## Si quelque chose ne marche pas

| Problème | Solution |
|---|---|
| Un service n'est pas `healthy` | `docker compose restart nom-du-service`, montrer Eureka en attendant |
| 503 après un redémarrage | Attendre 30 secondes : la gateway relit Eureka |
| Postman répond 401 partout | Jetons expirés : relancer le dossier 0 |
| La vidéo ne démarre pas | Bouton « Low latency » pour changer de mode de lecture, ou montrer une rediffusion |
| Plus d'Internet | Rien à faire : tout est local, visuels compris |
