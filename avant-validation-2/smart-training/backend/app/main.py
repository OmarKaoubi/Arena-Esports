from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, HTTPException, Query
from pydantic import BaseModel, Field
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from . import platform
from .auth import current_user, require_self_or_staff
from .db import Organisation, TrainingPlan, get_db, init_db
from .engine import fit_score, training_plan
from .events import start_consumer


@asynccontextmanager
async def lifespan(_app: FastAPI):
    init_db()
    start_consumer()
    yield


app = FastAPI(title="Smart Training & Matching", version="1.0.0", lifespan=lifespan,
              docs_url="/api/docs", openapi_url="/api/openapi.json")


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


@app.get("/api/health")
def health():
    return {"status": "UP"}


@app.get("/api/players")
def players(q: str = Query("", max_length=80)):
    return platform.search_players(q)


@app.get("/api/players/{player_id}/stats")
def stats(player_id: str):
    return platform.player_stats(player_id)


@app.get("/api/players/{player_id}/streams")
def streams(player_id: str):
    return platform.player_streams(platform.checked_id(player_id))


@app.get("/api/players/{player_id}/coaching")
def coaching(player_id: str):
    return platform.coaching_offers(platform.checked_id(player_id))


@app.get("/api/players/{player_id}/matches-fit")
def fits(player_id: str, db: Session = Depends(get_db)):
    """Organisations classées par compatibilité, pour chaque jeu où le joueur a des statistiques."""
    s = platform.player_stats(player_id)
    by_game = {g["gameId"]: g for g in s["games"]}
    orgs = db.query(Organisation).filter(Organisation.game_id.in_(list(by_game))).all()
    results = [{"organisation": org_json(o), **fit_score(by_game[o.game_id], o)} for o in orgs]
    return sorted(results, key=lambda r: r["score"], reverse=True)


@app.post("/api/players/{player_id}/training-plans", status_code=201)
def create_plan(player_id: str, game_id: int, user: dict = Depends(current_user), db: Session = Depends(get_db)):
    require_self_or_staff(player_id, user)
    s = platform.player_stats(player_id)
    game = next((g for g in s["games"] if g["gameId"] == game_id), None)
    if game is None:
        raise HTTPException(422, "Aucune statistique pour ce jeu : jouez au moins un match")
    plan = TrainingPlan(player_id=player_id, player_name=s["displayName"], game_id=game_id, content=training_plan(game))
    db.add(plan)
    db.commit()
    return plan_json(plan)


@app.get("/api/players/{player_id}/training-plans")
def list_plans(player_id: str, user: dict = Depends(current_user), db: Session = Depends(get_db)):
    require_self_or_staff(player_id, user)
    q = db.query(TrainingPlan).filter(TrainingPlan.player_id == player_id).order_by(TrainingPlan.id.desc())
    return [plan_json(p) for p in q.limit(10)]


@app.get("/api/organisations")
def organisations(db: Session = Depends(get_db)):
    return [org_json(o) for o in db.query(Organisation).order_by(Organisation.name)]


@app.post("/api/organisations", status_code=201)
def create_org(body: OrgIn, user: dict = Depends(current_user), db: Session = Depends(get_db)):
    if not user["roles"] & {"ADMIN", "ORGANIZER"}:
        raise HTTPException(403, "Réservé aux organisateurs et administrateurs")
    org = Organisation(**body.model_dump())
    db.add(org)
    try:
        db.commit()
    except IntegrityError:
        raise HTTPException(409, "Une organisation porte déjà ce nom")
    return org_json(org)
