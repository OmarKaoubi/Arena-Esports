-- Catalogue des jeux : fiche, personnages / cosmétiques / cartes / équipes, puis actualités et guides.
CREATE TABLE games (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    slug           VARCHAR(80)  NOT NULL,
    name           VARCHAR(80)  NOT NULL,
    publisher      VARCHAR(80)  NOT NULL,
    developer      VARCHAR(80)  NOT NULL,
    release_year   INT          NOT NULL,
    categories     VARCHAR(160) NOT NULL,
    team_format    VARCHAR(60)  NOT NULL,
    tagline        VARCHAR(160) NOT NULL,
    description    VARCHAR(1000) NOT NULL,
    logo_url       VARCHAR(300) NULL,
    cover_url      VARCHAR(300) NULL,
    banner_url     VARCHAR(300) NULL,
    background_url VARCHAR(300) NULL,
    accent         VARCHAR(7)   NOT NULL,
    official_url   VARCHAR(300) NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_game_slug UNIQUE (slug)
);

CREATE TABLE game_items (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    game_id     BIGINT       NOT NULL,
    kind        VARCHAR(20)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    subtitle    VARCHAR(100) NULL,
    description VARCHAR(400) NULL,
    image_url   VARCHAR(300) NULL,
    CONSTRAINT fk_item_game FOREIGN KEY (game_id) REFERENCES games (id),
    CONSTRAINT uk_item UNIQUE (game_id, kind, name)
);

CREATE TABLE articles (
    id           BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    kind         VARCHAR(10)   NOT NULL,
    game_id      BIGINT        NULL,
    title        VARCHAR(160)  NOT NULL,
    summary      VARCHAR(300)  NOT NULL,
    body         VARCHAR(6000) NOT NULL,
    source_name  VARCHAR(80)   NOT NULL,
    source_url   VARCHAR(300)  NULL,
    published_at DATETIME(6)   NOT NULL,
    CONSTRAINT fk_article_game FOREIGN KEY (game_id) REFERENCES games (id)
);
CREATE INDEX idx_article_kind ON articles (kind, published_at);
