"""Valide les jetons Keycloak du projet existant : un seul compte pour toute la plateforme."""
import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from .config import ISSUER, JWKS_URL

_bearer = HTTPBearer(auto_error=False)
_jwks = jwt.PyJWKClient(JWKS_URL)


def current_user(creds: HTTPAuthorizationCredentials | None = Depends(_bearer)) -> dict:
    if creds is None:
        raise HTTPException(401, "Connexion requise")
    try:
        key = _jwks.get_signing_key_from_jwt(creds.credentials).key
        claims = jwt.decode(creds.credentials, key, algorithms=["RS256"], issuer=ISSUER,
                            options={"verify_aud": False, "require": ["exp", "sub"]})
    except jwt.PyJWTError:
        raise HTTPException(401, "Jeton invalide ou expiré")
    return {"id": claims["sub"], "roles": set((claims.get("realm_access") or {}).get("roles", []))}


def require_self_or_staff(player_id: str, user: dict):
    if user["id"] != player_id and not user["roles"] & {"ADMIN", "ORGANIZER"}:
        raise HTTPException(403, "Réservé au joueur lui-même ou à un organisateur")
