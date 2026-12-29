-- À exécuter UNE SEULE FOIS si vous aviez déjà des notes ELO avant l'extraction de rating-service.
-- Copie les notes de esport_match_db.player_ratings vers esport_rating_db.player_ratings.
-- Prérequis : rating-service a démarré une fois (Flyway a créé ses tables) ; même serveur MySQL.
--   mysql -h127.0.0.1 -P3307 -uroot -p < scripts/migrate-ratings.sql
INSERT IGNORE INTO esport_rating_db.player_ratings
    (player_id, game_id, version, display_name, elo, matches_played, wins, losses)
SELECT r.player_id, r.game_id, 0, p.display_name, r.elo, r.matches_played, r.wins, r.losses
FROM esport_match_db.player_ratings r
LEFT JOIN esport_match_db.players p ON p.id = r.player_id;
