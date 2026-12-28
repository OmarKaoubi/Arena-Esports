-- État du schéma avant l'introduction de Flyway. IF NOT EXISTS : sans danger sur une base existante
-- (baseline-on-migrate), et crée tout sur une base vide.
CREATE TABLE IF NOT EXISTS players (
    id           VARCHAR(64)  NOT NULL,
    username     VARCHAR(255) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    email        VARCHAR(255),
    created_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS tournaments (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    version          BIGINT       NOT NULL DEFAULT 0,
    name             VARCHAR(255) NOT NULL,
    game_id          BIGINT       NOT NULL,
    start_date       DATETIME(6),
    end_date         DATETIME(6),
    max_participants INT,
    status           VARCHAR(32)  NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS tournament_registrations (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    tournament_id BIGINT      NOT NULL,
    player_id     VARCHAR(64) NOT NULL,
    registered_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_registration UNIQUE (tournament_id, player_id),
    CONSTRAINT fk_registration_tournament FOREIGN KEY (tournament_id) REFERENCES tournaments (id)
);

CREATE TABLE IF NOT EXISTS matches (
    id                  BIGINT      NOT NULL AUTO_INCREMENT,
    tournament_id       BIGINT,
    game_id             BIGINT      NOT NULL,
    first_player_id     VARCHAR(64) NOT NULL,
    second_player_id    VARCHAR(64) NOT NULL,
    first_player_score  INT,
    second_player_score INT,
    winner_id           VARCHAR(64),
    round               INT,
    scheduled_at        DATETIME(6),
    status              VARCHAR(32) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_match_tournament FOREIGN KEY (tournament_id) REFERENCES tournaments (id)
);
