#!/bin/bash
# Exécuté une seule fois, à la création du volume : une base et un utilisateur par microservice.
# Chaque utilisateur n'a de droits que sur sa propre base.
set -e
create() { # base utilisateur
  mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS $1 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '$2'@'%' IDENTIFIED BY '$SERVICES_DB_PASSWORD';
GRANT ALL PRIVILEGES ON $1.* TO '$2'@'%';
SQL
}
create esport_match_db  match_svc
create esport_rating_db rating_svc
create coaching_db      coaching_svc
create wallet_db        wallet_svc
create store_db         store_svc
create recruitment_db   recruitment_svc
