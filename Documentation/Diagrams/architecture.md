# Architecture finale — Arena Esports

```mermaid
flowchart LR
    U([👤 Joueur / Coach]) --> F[Frontend Angular<br/>nginx :4200]
    F -- login PKCE --> K[Keycloak :8180<br/>realm esport]
    F -- "HTTP + Bearer JWT" --> G[API Gateway :8090<br/>validation JWT, CORS, Swagger]

    G -- lb://coaching-service --> C[coaching-service<br/>H2]
    G -- lb://wallet-service --> W[wallet-service :8082<br/>H2]
    G -- lb://store-inventory-service --> S[store-inventory-service :8085<br/>H2]
    G -- lb://recruitment-service --> R[recruitment-service :8083<br/>MySQL]
    G -.-> P[Microservice partagé<br/>Omar]

    C -- "S1 Feign : solde" --> W
    C -- "S2 Feign : réduction" --> R

    R -- "A1 offre acceptée" --> MQ[(RabbitMQ<br/>esport.events)]
    MQ -- A1 --> C
    C -- "A2 inventory.coaching-completed" --> MQ
    MQ -- A2 --> W

    E[Eureka] -.-|enregistrement| C & W & S & R & G
    CS[Config Server<br/>config-repo] -.-|configuration| C & G
    C -- PaymentIntent --> ST[[Stripe test]]
```

- Tous les appels du front passent par la **Gateway** (routes `lb://`).
- **Synchrone** : OpenFeign par nom de service (Eureka) + Resilience4j (repli).
- **Asynchrone** : RabbitMQ, publication après commit (`@TransactionalEventListener`).
- Tout est lancé par `Backend/docker-compose.yml`.