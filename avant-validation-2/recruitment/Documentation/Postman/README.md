Importer `Recruitment-Validation2.postman_collection.json` dans Postman (File > Import).
Variables de collection : `gateway` (http://localhost:8095), `keycloak` (http://localhost:8180).
Exécuter d'abord le dossier **1 - Jetons Keycloak** : il enregistre `token_recruiter` et `token_player`.
Postman en mode « Lightweight API Client » ne sait pas lancer un dossier : exécuter les requêtes une par une.
Si les scripts ne s'exécutent pas (client allégé sans compte), copier le `access_token` de la réponse
et le coller dans Authorization > Bearer Token des requêtes suivantes.
