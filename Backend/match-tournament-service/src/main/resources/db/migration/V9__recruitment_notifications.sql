-- Notifications du microservice Recrutement (candidature reçue, candidature acceptée).
-- (player_id, application_id, type) est unique : l'événement peut être livré plusieurs fois, l'alerte n'est créée qu'une fois.
ALTER TABLE notifications ADD COLUMN application_id BIGINT NULL;
ALTER TABLE notifications ADD CONSTRAINT uk_notification_application UNIQUE (player_id, application_id, type);
