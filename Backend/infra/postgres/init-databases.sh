#!/bin/sh
# Exécuté une seule fois, à la création du volume : une base et un propriétaire par microservice.
set -e
for svc in stream smart_training; do
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -v pw="$SERVICES_DB_PASSWORD" <<SQL
CREATE USER ${svc}_svc PASSWORD :'pw';
CREATE DATABASE ${svc}_db OWNER ${svc}_svc;
REVOKE CONNECT ON DATABASE ${svc}_db FROM PUBLIC;
SQL
done
