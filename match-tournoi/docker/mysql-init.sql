-- Une base par microservice ; l'utilisateur "esport" (créé par MYSQL_USER) n'a accès qu'à elles.
CREATE DATABASE IF NOT EXISTS esport_match_db  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS esport_rating_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON esport_match_db.*  TO 'esport'@'%';
GRANT ALL PRIVILEGES ON esport_rating_db.* TO 'esport'@'%';
FLUSH PRIVILEGES;
