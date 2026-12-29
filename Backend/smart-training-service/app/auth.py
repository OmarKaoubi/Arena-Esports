"""Valide les jetons Keycloak du projet existant : un seul compte pour toute la plateforme."""
import time

import httpx
import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from .config import ACCOUNT_STATUS_URL, ISSUER, JWKS_URL

_bearer = HTTPBearer(auto_error=False)
_jwks = jwt.PyJWKClient(JWKS_URL)
_REFUSED = {"BLOCKED": "Ton compte a été bloqué par un administrateur", "DELETED": "Ce compte a été supprimé"}
_statuses: dict[str, tuple[str, float]] = {}


def _account_status(user_id: str) -> str:
    """Gardé 10 s. Si match-tournament-service ne répond pas, le compte est considéré actif."""
    known = _statuses.get(user_id)
    if known and time.monotonic() < known[1]:
        return known[0]
    try:
        status = httpx.get(f"{ACCOUNT_STATUS_URL}/internal/accounts/{user_id}/status", timeout=1).json()["status"]
    except (httpx.HTTPError, ValueError, KeyError):
        status = "ACTIVE"
    if len(_statuses) > 10_000:
        _statuses.clear()
    _statuses[user_id] = (status, time.monotonic() + 10)
    return status


def current_user(creds: HTTPAuthorizationCredentials | None = Depends(_bearer)) -> dict:
    if creds is None:
        raise HTTPException(401, "Connexion requise", {"WWW-Authenticate": "Bearer"})
    try:
        key = _jwks.get_signing_key_from_jwt(creds.credentials).key
        claims = jwt.decode(creds.credentials, key, algorithms=["RS256"], issuer=ISSUER,
                            options={"verify_aud": False, "require": ["exp", "sub"]})
    except jwt.PyJWTError:
        raise HTTPException(401, "Jeton invalide ou expiré", {"WWW-Authenticate": "Bearer"})
    # la gateway refuse déjà un compte bloqué ; vérifié ici aussi, au cas où le service est appelé directement
    if ACCOUNT_STATUS_URL and (refused := _REFUSED.get(_account_status(claims["sub"]))):
        raise HTTPException(403, refused)
    return {"id": claims["sub"], "roles": set((claims.get("realm_access") or {}).get("roles", [])),
            "token": creds.credentials}


def require_self_or_staff(player_id: str, user: dict):
    if user["id"] != player_id and not user["roles"] & {"ADMIN", "ORGANIZER"}:
        raise HTTPException(403, "Réservé au joueur lui-même ou à un organisateur")
