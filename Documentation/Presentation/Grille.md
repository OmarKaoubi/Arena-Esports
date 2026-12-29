# Grille de la validation 2

« Vérifié » veut dire : testé sur la plateforme démarrée le 29 décembre 2026, pas seulement relu.

## Équipe

| Critère | Ce qui répond | Preuve | État |
|---|---|---|---|
| **E1** Eureka et gateway (2) | Neuf applications inscrites, routes `lb://`, aucun port de microservice publié | `verify_platform.py`, page Eureka | Vérifié |
| **E2** Keycloak (1,5) | Realm `esport`, un client par site, cinq rôles, jeton contrôlé par la gateway et par chaque service | 401 et 403 testés sur les huit services, export dans `Documentation/Keycloak` | Vérifié |
| **E3** Communication (3) | OpenFeign par nom de service, replis, RabbitMQ, messages gardés pendant une panne | `verify_platform.py --panne`, diagrammes 02, 03 et 06 | Vérifié |
| **E4** Docker Compose (2) | Une commande lance bases, Keycloak, RabbitMQ, Eureka, gateway, services et sites ; réseau, variables, volumes, `depends_on`, healthchecks | Démarrage depuis des volumes vides : 92 secondes, images déjà construites | Vérifié |
| **E5** Microservice avancé partagé (1,5) | stream-service : Eureka, gateway, jeton ; utilisé par NexusPlay, Smart Training et les notifications | `demo_live.py`, diagramme 04 | Vérifié |
| **E6** (1) | Diagrammes, README avec les écarts, présentation | `Documentation/` | Prêt, à relire en équipe |

## Individuel

| Critère | match-tournament | rating | coaching | wallet | store | recruitment | smart-training | stream |
|---|---|---|---|---|---|---|---|---|
| **I1** CRUD par la gateway avec jeton | oui | oui | oui | oui | oui | oui | oui | oui |
| **I1** Validation (400) en Problem Details | oui | oui | oui | oui | oui | oui | oui | oui |
| **I2** OpenAPI par la gateway | oui | oui | oui | oui | oui | oui | oui | oui |
| Tests automatiques réussis | 18 | 8 | 30 | 7 | 8 | 14 | 40 | 87 |

| Critère | État |
|---|---|
| **I3** Commits réguliers, branches | L'historique de chaque branche est relié à la version 2. **Chacun doit pouvoir commenter ses propres commits.** |
| **I4** Démonstration, **I5** questions | Préparées dans `Soutenance.md` et `Questions-individuelles.md`. **À répéter ensemble.** |

Autres tests : gateway 15, sites web 91 (NexusPlay 27, Arena Live 34, Recrutement 12, Boutique 9, Coaching 9). Total : **318 tests réussis**, et 1 test de coaching ignoré (démarrage complet, qui demande les autres services). Postman : 71 requêtes, 86 contrôles réussis.

## Refaire les vérifications

```bash
cd Backend
python scripts/verify_platform.py
python scripts/verify_platform.py --panne
npx newman run ../Documentation/Postman/NexusPlay-V2.postman_collection.json
```

## Reste à faire par l'équipe

- [ ] Confirmer qui présente quel microservice.
- [ ] Relire les écarts avec la validation 1.
- [ ] Réunir la branche `feature/validation-2` à `main` et placer le tag `v2.0` la veille avant 23 h 59.
- [ ] Construire les images sur l'ordinateur de la soutenance, avec Internet, avant le jour J.
- [ ] Répéter une fois en 30 minutes.
