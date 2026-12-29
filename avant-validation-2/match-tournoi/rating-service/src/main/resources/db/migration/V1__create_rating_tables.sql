-- IF NOT EXISTS : sans danger sur une base déjà créée par Hibernate (baseline-on-migrate)
CREATE TABLE IF NOT EXISTS player_ratings (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    player_id      VARCHAR(64)  NOT NULL,
    game_id        BIGINT       NOT NULL,
    version        BIGINT       NOT NULL DEFAULT 0,
    display_name   VARCHAR(255),
    elo            INT,
    matches_played INT,
    wins           INT,
    losses         INT,
    PRIMARY KEY (id),
    CONSTRAINT uk_player_game UNIQUE (player_id, game_id)
);

CREATE TABLE IF NOT EXISTS processed_matches (
    match_id     BIGINT NOT NULL,
    processed_at DATETIME(6) NOT NULL,
    PRIMARY KEY (match_id)
);
