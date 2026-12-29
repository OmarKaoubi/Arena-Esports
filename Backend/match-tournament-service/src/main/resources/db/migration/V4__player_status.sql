-- Gestion des comptes par l'admin : actif / bloqué / supprimé (anonymisé)
ALTER TABLE players ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE';
CREATE INDEX idx_players_status ON players (status);
