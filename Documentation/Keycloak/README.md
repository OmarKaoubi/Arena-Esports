# Realm `esport`

- `esport-realm-export.json` : export réel, produit par l'API d'administration de Keycloak 26.4 (clients, rôles, réglages). Les secrets y sont masqués par Keycloak et cette forme d'export ne contient pas les utilisateurs.
- [`Backend/infra/keycloak/esport-realm.json`](../../Backend/infra/keycloak/esport-realm.json) : fichier importé automatiquement au premier démarrage, avec les comptes de démonstration. C'est lui qu'il faut utiliser pour recréer le realm.

Cinq rôles : `ADMIN`, `ORGANIZER`, `PLAYER`, `COACH`, `RECRUITER`. Un client public (PKCE) par site, et `esport-admin-service`, compte de service qui permet à match-tournament-service de bloquer ou supprimer un compte.
