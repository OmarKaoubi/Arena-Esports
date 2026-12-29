-- Avatar choisi par le joueur : NULL = avatar par défaut, 'av-NN' = image de la galerie, 'custom:<horodatage>' = image téléversée
ALTER TABLE players ADD COLUMN avatar VARCHAR(40) NULL;

CREATE TABLE player_avatar_images (
    player_id    VARCHAR(64) NOT NULL PRIMARY KEY,
    content_type VARCHAR(32) NOT NULL,
    data         MEDIUMBLOB  NOT NULL
);
