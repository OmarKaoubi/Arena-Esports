-- Notifications des joueurs (ex. « le tournoi X commence bientôt »).
-- (player_id, tournament_id, type) est unique : une même alerte n'est créée qu'une seule fois par joueur et par tournoi.
CREATE TABLE notifications (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    player_id     VARCHAR(64)  NOT NULL,
    tournament_id BIGINT       NULL,
    type          VARCHAR(40)  NOT NULL,
    title         VARCHAR(160) NOT NULL,
    message       VARCHAR(400) NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    read_at       DATETIME(6)  NULL,
    CONSTRAINT uk_notification_once UNIQUE (player_id, tournament_id, type),
    INDEX idx_notification_player (player_id, created_at)
);
