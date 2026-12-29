-- Notifications du microservice Coaching (réservation, confirmation, annulation, fin de séance).
-- (player_id, booking_id, type) est unique : l'événement peut être livré plusieurs fois, l'alerte n'est créée qu'une fois.
ALTER TABLE notifications ADD COLUMN booking_id BIGINT NULL;
ALTER TABLE notifications ADD CONSTRAINT uk_notification_booking UNIQUE (player_id, booking_id, type);
