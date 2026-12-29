import os

DATABASE_URL = os.getenv("DATABASE_URL", "postgresql+psycopg://smart:smart@localhost:5432/smart_training")
# API du projet existant (gateway) : source des joueurs, notes ELO et matchs
PLATFORM_URL = os.getenv("PLATFORM_URL", "http://localhost:8090")
# L'émetteur est celui vu par le navigateur ; les clés publiques peuvent venir d'une autre adresse (réseau Docker)
ISSUER = os.getenv("KEYCLOAK_ISSUER", "http://localhost:8180/realms/esport")
JWKS_URL = os.getenv("JWKS_URL", ISSUER + "/protocol/openid-connect/certs")
# Statut des comptes (bloqué / supprimé), lu dans match-tournament-service ; vide = pas de vérification
ACCOUNT_STATUS_URL = os.getenv("ACCOUNT_STATUS_URL", "")
RABBIT_URL = os.getenv("RABBIT_URL", "amqp://guest:guest@localhost:5672/%2F")
