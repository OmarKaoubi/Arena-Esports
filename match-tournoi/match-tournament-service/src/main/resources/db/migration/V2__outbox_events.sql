-- Outbox transactionnelle : les événements à publier sont écrits avec le changement métier.
-- (L'ancienne table player_ratings n'est plus utilisée : les notes vivent dans rating-service.)
CREATE TABLE outbox_events (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    routing_key VARCHAR(255) NOT NULL,
    message_id  VARCHAR(100) NOT NULL,
    payload     TEXT         NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    sent_at     DATETIME(6),
    PRIMARY KEY (id)
);

CREATE INDEX idx_outbox_pending ON outbox_events (sent_at, id);
