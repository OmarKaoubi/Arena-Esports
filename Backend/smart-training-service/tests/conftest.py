"""Tests sans rien d'autre à lancer : base SQLite temporaire, plateforme et Keycloak simulés."""
import os
import tempfile

os.environ["DATABASE_URL"] = "sqlite:///" + os.path.join(tempfile.mkdtemp(), "test.db").replace("\\", "/")
os.environ["ACCOUNT_STATUS_URL"] = ""

import time  # noqa: E402
from types import SimpleNamespace  # noqa: E402

import jwt  # noqa: E402
import pytest  # noqa: E402
from cryptography.hazmat.primitives.asymmetric import rsa  # noqa: E402
from fastapi import HTTPException  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402

from app import auth, platform  # noqa: E402
from app.config import ISSUER  # noqa: E402
from app.db import Base, engine, init_db  # noqa: E402
from app.main import app  # noqa: E402

KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)


@pytest.fixture(autouse=True)
def clean(monkeypatch):
    Base.metadata.drop_all(engine)
    init_db()
    auth._statuses.clear()
    monkeypatch.setattr(auth._jwks, "get_signing_key_from_jwt", lambda _t: SimpleNamespace(key=KEY.public_key()))


@pytest.fixture
def client():
    return TestClient(app)      # sans « with » : l'écoute de RabbitMQ n'est pas démarrée


@pytest.fixture
def token():
    def make(sub="p-1", *roles, key=KEY, issuer=ISSUER, ttl=60):
        claims = {"sub": sub, "iss": issuer, "exp": int(time.time()) + ttl, "realm_access": {"roles": list(roles)}}
        return {"Authorization": "Bearer " + jwt.encode(claims, key, algorithm="RS256")}
    return make


def match(i, first, second, s1, s2, game=1, tournament=None):
    return {"id": i, "gameId": game, "tournamentId": tournament, "firstPlayerId": first, "secondPlayerId": second,
            "firstPlayerName": first.upper(), "secondPlayerName": second.upper(), "firstPlayerScore": s1,
            "secondPlayerScore": s2, "winnerId": first if s1 > s2 else second}


@pytest.fixture
def tournaments(monkeypatch):
    """La plateforme de tournois : p-1 a gagné 2 matchs puis perdu le dernier."""
    answers = {
        "/api/players/p-1": {"displayName": "Amine", "ratings": [
            {"gameId": 1, "elo": 1020, "matchesPlayed": 3, "wins": 2, "losses": 1}]},
        "/api/players/p-2": {"displayName": "Yassine", "ratings": []},
        "/api/matches": {"content": [match(1, "p-1", "p-2", 2, 0, tournament=9), match(2, "p-2", "p-1", 1, 2),
                                     match(3, "p-1", "p-3", 0, 2)]},
        "/api/tournaments": {"content": [{"id": 9, "name": "Carthage Cup"}]},
        "/api/ratings": [{"playerId": "p-3"}, {"playerId": "p-1"}],
    }

    def get(path, _params=None, _token=None):
        if path not in answers:
            raise HTTPException(404, "Joueur introuvable")
        if isinstance(answers[path], Exception):
            raise answers[path]
        return answers[path]

    monkeypatch.setattr(platform, "_get", get)
    return answers
