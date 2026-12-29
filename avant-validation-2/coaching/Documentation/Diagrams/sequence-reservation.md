# Scénario 1 — Réservation et paiement d'une séance

```mermaid
sequenceDiagram
    actor J as Joueur
    participant F as Front Angular
    participant K as Keycloak
    participant G as Gateway
    participant C as coaching-service
    participant R as recruitment-service
    participant W as wallet-service
    participant S as Stripe

    J->>F: Se connecter
    F->>K: Login (PKCE)
    K-->>F: Jeton JWT (rôle PLAYER, player_id)
    J->>F: Réserver un créneau
    F->>G: POST /api/coaching/bookings (Bearer)
    G->>G: Validation JWT + rôle
    G->>C: lb://coaching-service
    C->>R: S2 Feign : réduction du joueur ?
    alt recruitment indisponible
        C->>C: Repli : copie locale (reçue par A1)
    else disponible
        R-->>C: Réduction (ex. 20 %)
    end
    C->>W: S1 Feign : solde du joueur
    alt solde insuffisant
        C-->>F: 409 « Solde insuffisant »
    else solde OK
        C->>S: Créer un PaymentIntent
        S-->>C: pi_...
        C->>C: Enregistrer (UNPAID) + publier coaching.booked
        C-->>F: 201 Created
    end
    J->>F: Payer (carte de test)
    F->>G: POST /api/coaching/bookings/{id}/pay
    G->>C: lb://coaching-service
    C->>S: Confirmer le paiement
    alt carte refusée
        C-->>F: Erreur, reste UNPAID
    else carte acceptée
        C-->>F: 200 PAID
    end
```