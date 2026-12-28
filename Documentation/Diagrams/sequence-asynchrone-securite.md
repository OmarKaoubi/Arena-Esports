# Scénario 2 — Communications asynchrones

```mermaid
sequenceDiagram
    participant R as recruitment-service
    participant MQ as RabbitMQ (esport.events)
    participant C as coaching-service
    participant W as wallet-service
    actor Co as Coach

    Note over R,C: A1 — offre de recrutement acceptée
    R->>MQ: Événement « offre acceptée »
    MQ->>C: OfferAcceptedListener
    C->>C: Copie locale de la réduction

    Note over Co,W: A2 — séance terminée
    Co->>C: Confirmer puis Terminer la séance
    C->>MQ: coaching.completed
    C->>MQ: inventory.coaching-completed
    MQ->>W: file wallet.transactions
    W->>W: Historique COACHING_COMPLETED
```

# Scénario 3 — Sécurité et panne

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant G as Gateway
    participant C as coaching-service
    participant W as wallet-service

    U->>G: Appel sans jeton
    G-->>U: 401 Unauthorized
    U->>G: Jeton PLAYER sur une route COACH
    G->>C: lb://coaching-service
    C-->>U: 403 Forbidden
    Note over W: docker compose stop wallet-service
    U->>G: Réserver (jeton valide)
    G->>C: lb://coaching-service
    C-xW: S1 Feign : aucune réponse
    C->>C: Circuit breaker → repli
    C-->>U: 503 Problem Details (service indisponible)
```