from contextlib import asynccontextmanager
from http import HTTPStatus
from typing import Literal

from fastapi import APIRouter, Depends, FastAPI, HTTPException, Query, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session
from starlette.exceptions import HTTPException as StarletteHTTPException

from . import eureka, platform
from .auth import current_user, require_self_or_staff
from .config import GATEWAY_URL
from .db import Organisation, TrainingPlan, get_db, init_db
from .engine import fit_score, training_plan
from .events import start_consumer
from .starter import starter_plan


@asynccontextmanager
async def lifespan(_app: FastAPI):
    init_db()
    start_consumer()
    stop = eureka.start()
    yield
    stop()          # quitte le registre tout de suite : la gateway n'attend pas l'expiration du bail


app = FastAPI(title="Smart Training & Matching API", version="2.0", lifespan=lifespan,
              docs_url=None, redoc_url=None, openapi_url="/v3/api-docs",
              servers=[{"url": GATEWAY_URL, "description": "API Gateway"}],
              description="Statistiques, compatibilité avec les clubs et plans d'entraînement. "
                          "Tous les appels passent par la gateway.")


class Problem(BaseModel):
    """Erreur au format Problem Details (RFC 9457)."""
    type: str = "about:blank"
    title: str
    status: int
    detail: str
    instance: str


def errors(*codes: int) -> dict:
    texts = {400: "Données invalides", 401: "Jeton absent, expiré ou invalide", 403: "Rôle insuffisant",
             404: "Ressource introuvable", 409: "Règle métier non respectée", 503: "Service momentanément indisponible"}
    return {c: {"description": texts[c], "content": {"application/problem+json": {"schema": {"$ref": "#/components/schemas/Problem"}}}}
            for c in codes}


def problem(request: Request, status: int, detail: str, headers: dict | None = None) -> JSONResponse:
    """« message » répète « detail » : c'est le champ que lisent certains sites de la plateforme."""
    return JSONResponse({"type": "about:blank", "title": HTTPStatus(status).phrase, "status": status, "detail": detail,
                         "instance": request.url.path, "message": detail},
                        status, headers, media_type="application/problem+json")


@app.exception_handler(StarletteHTTPException)
async def http_error(request: Request, e: StarletteHTTPException):
    return problem(request, e.status_code, str(e.detail), e.headers)


@app.exception_handler(RequestValidationError)
async def invalid(request: Request, e: RequestValidationError):
    return problem(request, 400, ", ".join(f"{x['loc'][-1]} : {x['msg']}" for x in e.errors()))


def custom_openapi() -> dict:
    """FastAPI annonce des 422 : ici une donnée invalide répond 400, au format Problem Details."""
    if not app.openapi_schema:
        api = FastAPI.openapi(app)
        api["components"]["schemas"]["Problem"] = Problem.model_json_schema()
        for path in api["paths"].values():
            for operation in path.values():
                if operation["responses"].pop("422", None):
                    operation["responses"].update({str(k): v for k, v in errors(400).items() if str(k) not in operation["responses"]})
        app.openapi_schema = api
    return app.openapi_schema


app.openapi = custom_openapi
api = APIRouter(prefix="/api/training")


class OrgIn(BaseModel):
    name: str = Field(min_length=2, max_length=80)
    city: str = Field(min_length=2, max_length=60)
    game_id: int = Field(ge=1)
    target_elo: int = Field(ge=0, le=4000)
    min_matches: int = Field(ge=0, le=1000)
    min_win_rate: int = Field(ge=0, le=100)
    description: str = Field(default="", max_length=300)


def org_json(o: Organisation) -> dict:
    return {"id": o.id, "name": o.name, "city": o.city, "gameId": o.game_id, "targetElo": o.target_elo,
            "minMatches": o.min_matches, "minWinRate": o.min_win_rate, "description": o.description}


def plan_json(p: TrainingPlan) -> dict:
    return {"id": p.id, "playerId": p.player_id, "playerName": p.player_name, "gameId": p.game_id,
            "createdAt": p.created_at.isoformat(), "outdated": p.outdated, **p.content}


@api.get("/health")
def health():
    return {"status": "UP"}


@api.get("/players")
def players(q: str = Query("", max_length=80)):
    return platform.search_players(q)


@api.get("/players/{player_id}/stats", responses=errors(404, 503))
def stats(player_id: str):
    return platform.player_stats(player_id)


@api.get("/players/{player_id}/streams")
def streams(player_id: str):
    return platform.player_streams(platform.checked_id(player_id))


@api.get("/players/{player_id}/coaching")
def coaching(player_id: str, game_id: int | None = None):
    return platform.coaching_offers(platform.checked_id(player_id), game_id)


@api.get("/players/{player_id}/matches-fit")
def fits(player_id: str, db: Session = Depends(get_db)):
    """Organisations classées par compatibilité, pour chaque jeu où le joueur a des statistiques."""
    s = platform.player_stats(player_id)
    by_game = {g["gameId"]: g for g in s["games"]}
    orgs = db.query(Organisation).filter(Organisation.game_id.in_(list(by_game))).all()
    results = [{"organisation": org_json(o), **fit_score(by_game[o.game_id], o)} for o in orgs]
    return sorted(results, key=lambda r: r["score"], reverse=True)


Level = Literal["DEBUTANT", "REGULIER", "COMPETITEUR"]


def first_plan(player_id: str, game_id: int | None, level: str, hours: int, user: dict, db: Session) -> tuple[int, dict]:
    known = platform.starting_point(platform.checked_id(player_id), game_id, user["token"] if user["id"] == player_id else None)
    game = known["game"]
    club = db.query(Organisation).filter(Organisation.game_id == game["id"]).order_by(
        Organisation.min_matches, Organisation.min_win_rate, Organisation.target_elo).first()
    return game["id"], starter_plan(game, level, hours, known["event"], known["opponent"], club)


@api.get("/players/{player_id}/starter-plan", responses=errors(401, 403, 404, 503))
def preview_starter_plan(player_id: str, game_id: int | None = None, level: Level = "DEBUTANT", hours: int = Query(5, ge=2, le=20),
                         user: dict = Depends(current_user), db: Session = Depends(get_db)):
    """Plan de départ d'un joueur sans match (non enregistré). Sans game_id, le jeu vient de son prochain tournoi."""
    require_self_or_staff(player_id, user)
    game, content = first_plan(player_id, game_id, level, hours, user, db)
    return {"playerId": player_id, "gameId": game, "outdated": False, **content}


@api.post("/players/{player_id}/training-plans", status_code=201, responses=errors(401, 403, 404, 409, 503))
def create_plan(player_id: str, game_id: int, level: Level | None = None, hours: int = Query(5, ge=2, le=20),
                user: dict = Depends(current_user), db: Session = Depends(get_db)):
    """Plan calculé sur les matchs du jeu. Sans match, indiquer son niveau (level) donne un plan de départ."""
    require_self_or_staff(player_id, user)
    s = platform.player_stats(player_id)
    game = next((g for g in s["games"] if g["gameId"] == game_id), None)
    if game is None and level is None:
        raise HTTPException(409, "Aucune statistique pour ce jeu : jouez au moins un match, ou indiquez votre niveau")
    content = training_plan(game) if game else first_plan(player_id, game_id, level, hours, user, db)[1]
    plan = TrainingPlan(player_id=player_id, player_name=s["displayName"], game_id=game_id, content=content)
    db.add(plan)
    db.commit()
    return plan_json(plan)


@api.get("/players/{player_id}/training-plans", responses=errors(401, 403))
def list_plans(player_id: str, user: dict = Depends(current_user), db: Session = Depends(get_db)):
    require_self_or_staff(player_id, user)
    q = db.query(TrainingPlan).filter(TrainingPlan.player_id == player_id).order_by(TrainingPlan.id.desc())
    return [plan_json(p) for p in q.limit(10)]


@api.delete("/players/{player_id}/training-plans/{plan_id}", status_code=204, responses=errors(401, 403, 404))
def delete_plan(player_id: str, plan_id: int, user: dict = Depends(current_user), db: Session = Depends(get_db)):
    require_self_or_staff(player_id, user)
    plan = db.get(TrainingPlan, plan_id)
    if plan is None or plan.player_id != player_id:
        raise HTTPException(404, "Plan d'entraînement introuvable")
    db.delete(plan)
    db.commit()


def require_staff(user: dict = Depends(current_user)) -> dict:
    if not user["roles"] & {"ADMIN", "ORGANIZER"}:
        raise HTTPException(403, "Réservé aux organisateurs et administrateurs")
    return user


def find_org(org_id: int, db: Session) -> Organisation:
    org = db.get(Organisation, org_id)
    if org is None:
        raise HTTPException(404, "Organisation introuvable")
    return org


def save(db: Session, org: Organisation) -> dict:
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(409, "Une organisation porte déjà ce nom")
    return org_json(org)


@api.get("/organisations")
def organisations(db: Session = Depends(get_db)):
    return [org_json(o) for o in db.query(Organisation).order_by(Organisation.name)]


@api.get("/organisations/{org_id}", responses=errors(404))
def organisation(org_id: int, db: Session = Depends(get_db)):
    return org_json(find_org(org_id, db))


@api.post("/organisations", status_code=201, responses=errors(401, 403, 409))
def create_org(body: OrgIn, _user: dict = Depends(require_staff), db: Session = Depends(get_db)):
    org = Organisation(**body.model_dump())
    db.add(org)
    return save(db, org)


@api.put("/organisations/{org_id}", responses=errors(401, 403, 404, 409))
def update_org(org_id: int, body: OrgIn, _user: dict = Depends(require_staff), db: Session = Depends(get_db)):
    org = find_org(org_id, db)
    for field, value in body.model_dump().items():
        setattr(org, field, value)
    return save(db, org)


@api.delete("/organisations/{org_id}", status_code=204, responses=errors(401, 403, 404))
def delete_org(org_id: int, _user: dict = Depends(require_staff), db: Session = Depends(get_db)):
    db.delete(find_org(org_id, db))
    db.commit()


app.include_router(api)
