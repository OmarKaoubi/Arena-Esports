-- Notifications « un joueur de ton tournoi est en direct » (événement stream.started du microservice Stream).
-- (player_id, stream_id) est unique : l'événement peut être livré plusieurs fois, l'alerte n'est créée qu'une fois.
ALTER TABLE notifications ADD COLUMN stream_id VARCHAR(36) NULL;
ALTER TABLE notifications ADD CONSTRAINT uk_notification_stream UNIQUE (player_id, stream_id);
